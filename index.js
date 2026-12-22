// Order matters: Expo installs `structuredClone`, the polyfills need it, Dexie reads `indexedDB` when first imported.
import "expo";
import "./src/polyfills";
import { registerRootComponent } from "expo";
import App from "./src/App";

registerRootComponent(App);
