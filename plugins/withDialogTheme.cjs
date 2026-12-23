const { AndroidConfig, withAndroidStyles } = require("expo/config-plugins");

/** Android's own dialogs (date, time, confirm) follow the app: always light, tinted with `colors.primary` of `src/ui/theme.ts`. */
module.exports = (config) => withAndroidStyles(config, (config) => {
  const parent = AndroidConfig.Styles.getAppThemeGroup();
  config.modResults = AndroidConfig.Styles.assignStylesValue(config.modResults, { add: true, parent, name: "colorAccent", value: "#884730" });
  config.modResults.resources.style.find(({ $ }) => $.name === parent.name).$.parent = "Theme.AppCompat.Light.NoActionBar";
  return config;
});
