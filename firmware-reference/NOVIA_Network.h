// ============================================================
// ACCESS POINT CONFIGURATION LOAD / SAVE
// ============================================================

// Remove obsolete V4.4 PIN credentials; dashboard access is local-network only.
void clearLegacyAuthConfig() {
  preferences.begin("novia", false);
  preferences.remove("authSalt");
  preferences.remove("authHash");
  preferences.end();
}

void loadAPConfig() {
  preferences.begin("novia", true);
  apSSID = preferences.getString("ap_ssid", DEFAULT_AP_SSID);
  apPASS = preferences.getString("ap_pass", DEFAULT_AP_PASS);
  preferences.end();

  // Recover safely if stored values are invalid.
  if (apSSID.length() == 0 || apSSID.length() > 32) apSSID = DEFAULT_AP_SSID;
  if (apPASS.length() < 8 || apPASS.length() > 63) apPASS = DEFAULT_AP_PASS;

  Serial.print("[NOVIA] AP SSID LOADED: ");
  Serial.println(apSSID);
}

void saveAPConfig(String ssid, String pass) {
  preferences.begin("novia", false);
  preferences.putString("ap_ssid", ssid);
  preferences.putString("ap_pass", pass);
  preferences.end();

  apSSID = ssid;
  apPASS = pass;
  Serial.println("[NOVIA] AP CONFIG SAVED TO NVS");
}

// ============================================================
// ACCESS POINT FOR MANUAL BROWSER ACCESS
// ============================================================

void startAccessPoint() {
  // Keep both interfaces enabled. Starting/restarting STA must never
  // switch the ESP32 to WIFI_STA-only mode.
  WiFi.mode(WIFI_AP_STA);

  // Configure the NOVIA SoftAP on its fixed local subnet.
  WiFi.softAPConfig(apIP, apGateway, apSubnet);

  bool started = WiFi.softAP(apSSID.c_str(), apPASS.c_str());

  if (started) {
    Serial.println("[NOVIA] AP STARTED - AP + STA MODE");
    Serial.print("[NOVIA] AP SSID: ");
    Serial.println(apSSID);
    Serial.print("[NOVIA] AP BROWSER URL: http://");
    Serial.println(WiFi.softAPIP());
  } else {
    Serial.println("[NOVIA] ERROR: SOFT AP START FAILED");
  }
}



// ============================================================
// 16. WIFI CONFIGURATION LOAD
// ============================================================

void loadWiFiConfig() {

  preferences.begin("novia", true);

  wifiSSID = preferences.getString("ssid", "");
  wifiPASS = preferences.getString("pass", "");

  preferences.end();

  wifiConfigured = wifiSSID.length() > 0;

  Serial.println("[NOVIA] WIFI CONFIG LOADED");

  if (wifiConfigured) {

    Serial.print("[NOVIA] SSID: ");
    Serial.println(wifiSSID);
  }
}

// ============================================================
// 17. WIFI CONFIGURATION SAVE
// ============================================================

void saveWiFiConfig(String ssid, String pass) {

  preferences.begin("novia", false);

  preferences.putString("ssid", ssid);
  preferences.putString("pass", pass);

  preferences.end();

  wifiSSID = ssid;
  wifiPASS = pass;

  wifiConfigured = true;

  // A new credential set invalidates any previous scan and retry schedule.
  if (scanRunning) {
    WiFi.scanDelete();
    scanRunning = false;
  }

  // Disconnect only STA. The NOVIA SoftAP and its local dashboard stay up.
  WiFi.disconnect(false, false);
  wifiRetryExponent = 0;
  wifiRetryInterval = WIFI_RETRY_BASE_MS;
  lastWiFiAttempt = millis() - WIFI_RETRY_BASE_MS; // queue an immediate attempt

  Serial.println("[NOVIA] WIFI CONFIG SAVED");
}

// ============================================================
// 18-19. WIFI CONNECTION + NON-BLOCKING RECONNECT MANAGER
// ============================================================

void connectWiFi() {
  if (!wifiConfigured || scanRunning) return;

  // Never switch to STA-only: local relay control must remain available
  // through the NOVIA SoftAP even when the router/internet is unavailable.
  if (WiFi.getMode() != WIFI_AP_STA) WiFi.mode(WIFI_AP_STA);

  Serial.println("[NOVIA] STARTING ROUTER WIFI (NOVIA AP REMAINS ACTIVE)");
  WiFi.begin(wifiSSID.c_str(), wifiPASS.c_str()); // asynchronous STA connect
  lastWiFiAttempt = millis();
}

void handleWiFi() {
  static bool staConnectedLogged = false;
  static unsigned long lastAPCheck = 0;
  const unsigned long now = millis();

  // AP health check is deliberately infrequent; do not restart a healthy AP.
  if ((unsigned long)(now - lastAPCheck) >= 10000UL) {
    lastAPCheck = now;
    if (WiFi.getMode() != WIFI_AP_STA || WiFi.softAPIP() != apIP) {
      Serial.println("[NOVIA] SOFTAP NOT READY - RESTORING AP+STA");
      startAccessPoint();
    }
  }

  if (!wifiConfigured) return;

  if (WiFi.status() == WL_CONNECTED) {
    if (!staConnectedLogged) {
      Serial.println("[NOVIA] ROUTER WIFI CONNECTED");
      Serial.print("[NOVIA] ROUTER IP / BROWSER URL: http://");
      Serial.println(WiFi.localIP());
      Serial.print("[NOVIA] NOVIA AP URL: http://");
      Serial.println(WiFi.softAPIP());
      Serial.print("[NOVIA] GATEWAY: ");
      Serial.println(WiFi.gatewayIP());
      staConnectedLogged = true;
    }
    wifiRetryExponent = 0;
    wifiRetryInterval = WIFI_RETRY_BASE_MS;
    return;
  }

  if (staConnectedLogged) {
    Serial.println("[NOVIA] ROUTER WIFI DISCONNECTED - LOCAL AP CONTROL STILL ACTIVE");
    staConnectedLogged = false;
    wifiRetryExponent = 0;
    wifiRetryInterval = WIFI_RETRY_BASE_MS;
    lastWiFiAttempt = now;
  }

  // Do not compete with the radio while the scanner is using it.
  if (scanRunning) return;

  if ((unsigned long)(now - lastWiFiAttempt) >= wifiRetryInterval) {
    Serial.printf("[NOVIA] WIFI RETRY (next interval %lu ms)\n", wifiRetryInterval);
    connectWiFi();
    if (wifiRetryExponent < 4) ++wifiRetryExponent;
    wifiRetryInterval = WIFI_RETRY_BASE_MS << wifiRetryExponent;
    if (wifiRetryInterval > WIFI_RETRY_MAX_MS) wifiRetryInterval = WIFI_RETRY_MAX_MS;
  }
}
// ============================================================

// ============================================================
// PER-DEVICE IDENTITY LOAD / SAVE (NVS)
// Each ESP32 stores its own friendly name in the existing
// "novia" Preferences namespace. MAC address remains hardware-derived.
// ============================================================
void loadDeviceIdentity() {
  preferences.begin("novia", true);
  deviceName = preferences.getString("device_name", "NOVIA HOME");
  preferences.end();

  deviceName.trim();
  if (deviceName.length() == 0 || deviceName.length() > 24) {
    deviceName = "NOVIA HOME";
  }

  Serial.print("[NOVIA] DEVICE NAME LOADED: ");
  Serial.println(deviceName);
  Serial.print("[NOVIA] DEVICE MAC: ");
  Serial.println(WiFi.macAddress());
}

void saveDeviceIdentity(const String &name) {
  String cleanName = name;
  cleanName.trim();
  if (cleanName.length() == 0 || cleanName.length() > 24) return;

  // Match the dashboard validation: letters, digits, spaces, dash, underscore.
  for (size_t i = 0; i < cleanName.length(); ++i) {
    const char c = cleanName[i];
    if (!((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') ||
          (c >= '0' && c <= '9') || c == ' ' || c == '-' || c == '_')) {
      return;
    }
  }

  preferences.begin("novia", false);
  preferences.putString("device_name", cleanName);
  preferences.end();

  deviceName = cleanName;
  Serial.print("[NOVIA] DEVICE NAME SAVED: ");
  Serial.println(deviceName);
}

// ============================================================
// BLYNK RUNTIME TEMPLATE + TOKEN CONFIGURATION (NVS)
// BLYNK_TEMPLATE_ID is mapped to blynkTemplateIdRuntime in NOVIA_Config.h.
// The official Blynk Arduino library reads this pointer when sending
// its device-info packet, allowing per-device Template IDs without rebuild.
// ============================================================
void loadBlynkConfig() {
  preferences.begin("novia", true);
  blynkTemplateId = preferences.getString("blynk_tid", "");
  blynkTemplateName = preferences.getString("blynk_tname", "");
  blynkAuthToken = preferences.getString("blynk_token", "");
  preferences.end();

  blynkTemplateId.trim();
  blynkTemplateName.trim();
  blynkAuthToken.trim();

  // Do not fall back to a compile-time template. Each unit must be
  // provisioned from its own local dashboard before Blynk is started.
  memset(blynkTemplateIdRuntime, 0, sizeof(blynkTemplateIdRuntime));
  memset(blynkTemplateNameRuntime, 0, sizeof(blynkTemplateNameRuntime));
  if (blynkTemplateId.length() < sizeof(blynkTemplateIdRuntime)) {
    strlcpy(blynkTemplateIdRuntime, blynkTemplateId.c_str(), sizeof(blynkTemplateIdRuntime));
  }
  if (blynkTemplateName.length() < sizeof(blynkTemplateNameRuntime)) {
    strlcpy(blynkTemplateNameRuntime, blynkTemplateName.c_str(), sizeof(blynkTemplateNameRuntime));
  }

  blynkConfigured = blynkTemplateId.startsWith("TMPL") &&
                    blynkTemplateId.length() >= 8 &&
                    blynkTemplateName.length() > 0 &&
                    blynkTemplateName.length() <= 63 &&
                    blynkAuthToken.length() >= 16 &&
                    blynkAuthToken.length() <= 64;

  Serial.printf("[NOVIA] BLYNK RUNTIME CONFIG: %s\n", blynkConfigured ? "READY" : "NEEDS SETUP FROM SYSTEM TAB");
  if (blynkTemplateId.length()) {
    Serial.print("[NOVIA] BLYNK TEMPLATE ID: ");
    Serial.println(blynkTemplateId);
  }
}

bool validBlynkConfig(const String &templateId, const String &templateName, const String &token) {
  return templateId.startsWith("TMPL") && templateId.length() >= 8 && templateId.length() < sizeof(blynkTemplateIdRuntime) &&
         templateName.length() > 0 && templateName.length() < sizeof(blynkTemplateNameRuntime) &&
         token.length() >= 16 && token.length() <= 64;
}

void saveBlynkConfig(String templateId, String templateName, String token) {
  templateId.trim();
  templateName.trim();
  token.trim();

  if (!validBlynkConfig(templateId, templateName, token)) return;

  // Stop the old session before changing the runtime template identity.
  if (Blynk.connected()) Blynk.disconnect();

  blynkTemplateId = templateId;
  blynkTemplateName = templateName;
  blynkAuthToken = token;
  strlcpy(blynkTemplateIdRuntime, blynkTemplateId.c_str(), sizeof(blynkTemplateIdRuntime));
  strlcpy(blynkTemplateNameRuntime, blynkTemplateName.c_str(), sizeof(blynkTemplateNameRuntime));

  preferences.begin("novia", false);
  preferences.putString("blynk_tid", blynkTemplateId);
  preferences.putString("blynk_tname", blynkTemplateName);
  preferences.putString("blynk_token", blynkAuthToken);
  preferences.end();

  blynkConfigured = true;
  Blynk.config(blynkAuthToken.c_str());
  lastBlynkAttempt = 0;
  blynkRetryExponent = 0;
  blynkRetryInterval = BLYNK_INTERVAL;
  Serial.println("[NOVIA] BLYNK TEMPLATE + TOKEN SAVED TO NVS; RECONNECT QUEUED");
}

void clearBlynkConfig() {
  if (Blynk.connected()) Blynk.disconnect();
  preferences.begin("novia", false);
  preferences.remove("blynk_tid");
  preferences.remove("blynk_tname");
  preferences.remove("blynk_token");
  preferences.end();
  blynkTemplateId = "";
  blynkTemplateName = "";
  blynkAuthToken = "";
  memset(blynkTemplateIdRuntime, 0, sizeof(blynkTemplateIdRuntime));
  memset(blynkTemplateNameRuntime, 0, sizeof(blynkTemplateNameRuntime));
  blynkConfigured = false;
  lastBlynkAttempt = 0;
  blynkRetryExponent = 0;
  blynkRetryInterval = BLYNK_INTERVAL;
  Serial.println("[NOVIA] BLYNK CONFIGURATION CLEARED");
}

// 20. BLYNK AUTO RECONNECT
// ============================================================

void handleBlynk() {
  if (WiFi.status() != WL_CONNECTED || !blynkConfigured) return;

  if (Blynk.connected()) {
    Blynk.run();
    return;
  }

  const unsigned long now = millis();
  if ((unsigned long)(now - lastBlynkAttempt) < blynkRetryInterval) return;

  Serial.printf("[NOVIA] CONNECTING BLYNK (retry interval %lu ms)\n", blynkRetryInterval);
  lastBlynkAttempt = now;

  // Keep each attempt bounded so local AP/dashboard/relay handling stays responsive.
  if (!Blynk.connect(100)) {
    if (blynkRetryExponent < 4) ++blynkRetryExponent;
    blynkRetryInterval = BLYNK_INTERVAL << blynkRetryExponent;
    if (blynkRetryInterval > BLYNK_RETRY_MAX_MS) blynkRetryInterval = BLYNK_RETRY_MAX_MS;
    Serial.printf("[NOVIA] BLYNK OFFLINE - NEXT RETRY IN %lu ms\n", blynkRetryInterval);
  }
}

