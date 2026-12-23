const { AndroidConfig, withAndroidStyles } = require("expo/config-plugins");

/** Tints Android's own dialogs (date, time, confirm) with `colors.primary` of `src/ui/theme.ts` instead of the platform's teal. */
module.exports = (config) => withAndroidStyles(config, (config) => {
  config.modResults = AndroidConfig.Styles.assignStylesValue(config.modResults, {
    add: true, parent: AndroidConfig.Styles.getAppThemeGroup(), name: "colorAccent", value: "#884730",
  });
  return config;
});
