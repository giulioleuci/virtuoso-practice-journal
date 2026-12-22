// Sign with the machine's debug key, as every release so far: Android refuses an update signed with another one.
const { withAppBuildGradle } = require("expo/config-plugins");

module.exports = (config) =>
  withAppBuildGradle(config, (cfg) => {
    cfg.modResults.contents = cfg.modResults.contents.replace(
      /storeFile file\(['"]debug\.keystore['"]\)/,
      'storeFile file(System.getProperty("user.home") + "/.android/debug.keystore")',
    );
    return cfg;
  });
