import { nativeApplicationVersion } from "expo-application";

const REPO = "giulioleuci/virtuoso-practice-journal";
export const APK_URL = `https://github.com/${REPO}/releases/latest/download/virtuoso.apk`;

/** True when semver `a` is newer than `b` (numeric parts only, optional leading "v"). */
export const isNewer = (a: string, b: string): boolean => {
  const n = (v: string) => v.replace(/^v/, "").split(".").map(Number);
  const [x, y] = [n(a), n(b)];
  for (let i = 0; i < 3; i++) if ((x[i] ?? 0) !== (y[i] ?? 0)) return (x[i] ?? 0) > (y[i] ?? 0);
  return false;
};

/** Latest GitHub release version when newer than this build, else null (offline/rate-limited also null). */
export async function newerRelease(): Promise<string | null> {
  try {
    const res = await fetch(`https://api.github.com/repos/${REPO}/releases/latest`);
    if (!res.ok) return null;
    const tag: string = (await res.json()).tag_name;
    return isNewer(tag, nativeApplicationVersion ?? "0") ? tag.replace(/^v/, "") : null;
  } catch {
    return null;
  }
}
