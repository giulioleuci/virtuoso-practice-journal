import { execSync } from "node:child_process";
import { readFileSync } from "node:fs";

const pkg = JSON.parse(readFileSync(new URL("./package.json", import.meta.url)));
// Build number = commit count (monotonic): the Android `versionCode`.
const build = Number(process.env.BUILD_NUMBER ?? (() => { try { return execSync("git rev-list --count HEAD").toString().trim(); } catch { return "1"; } })());
const paper = "#f8f6f2";
const faces = (fontFamily, file, weights, extra = []) => ({
  fontFamily,
  fontDefinitions: [...weights.map((weight) => ({ path: `./assets/fonts/${file}_${weight}.ttf`, weight })), ...extra],
});

export default {
  name: "Virtuoso",
  slug: "virtuoso",
  version: pkg.version,
  icon: "./assets/icon.png",
  orientation: "default",
  userInterfaceStyle: "light",
  backgroundColor: paper,
  experiments: { reactCompiler: true },
  android: {
    // Not the Capacitor id: the two apps keep separate storage, so both can be installed while data moves across by backup.
    package: "com.virtuoso.practicejournal.rn",
    versionCode: build,
    adaptiveIcon: { foregroundImage: "./assets/icon-maskable.png", backgroundColor: paper },
    permissions: ["android.permission.RECORD_AUDIO", "android.permission.MODIFY_AUDIO_SETTINGS", "android.permission.POST_NOTIFICATIONS", "android.permission.SCHEDULE_EXACT_ALARM", "android.permission.USE_EXACT_ALARM", "android.permission.RECEIVE_BOOT_COMPLETED"],
  },
  plugins: [
    ["expo-font", {
      android: {
        fonts: [
          faces("Atkinson", "atkinson", [400, 500, 600, 700]),
          faces("AtkinsonUI", "atkinsonui", [400, 500, 600, 700]),
          faces("Cormorant", "cormorant", [400, 500, 600], [{ path: "./assets/fonts/cormorant_400_italic.ttf", weight: 400, style: "italic" }]),
          faces("Manrope", "manrope", [400, 600]),
          faces("Icons", "icons", [400, 700]),
        ],
      },
    }],
    "expo-sqlite",
    "expo-sharing",
    ["expo-audio", { microphonePermission: "Virtuoso records practice clips that stay on this device." }],
    ["expo-splash-screen", { image: "./assets/icon.png", imageWidth: 192, backgroundColor: paper }],
    ["expo-notifications", { icon: "./assets/notification-icon.png" }],
    ["react-native-audio-api", { androidForegroundService: false, androidPermissions: ["android.permission.RECORD_AUDIO", "android.permission.MODIFY_AUDIO_SETTINGS"], iosBackgroundMode: false }],
    "@react-native-community/datetimepicker",
    "./plugins/withDialogTheme.cjs",
    "./plugins/withDebugKeystore.cjs",
  ],
};
