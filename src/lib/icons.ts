import {
  createLucideIcon,
  Check,
  Play,
  RotateCcw,
  ArrowRightCircle,
  ArrowRight,
  EyeOff,
  TrendingUp,
  BookPlus,
  Bookmark,
} from "lucide-react";

export {
  Check as CompleteIcon,
  Play as PlayIcon,
  RotateCcw as ResetIcon,
  ArrowRightCircle as CarryOverIcon,
  ArrowRight as ArrowRightIcon,
  EyeOff as HideIcon,
  TrendingUp as TrendIcon,
  BookPlus as SessionIcon,
  Bookmark as PresetIcon,
};

/** lucide ships no metronome: a trapezoid body and a swinging arm. */
export const MetronomeIcon = createLucideIcon("Metronome", [
  ["path", { d: "M7 21h10L14.5 4h-5z", key: "body" }],
  ["path", { d: "m12 16 4.5-9", key: "arm" }],
]);
