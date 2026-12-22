/** The app's icons: Material Symbols, plus a metronome, drawn as text from the font built by `scripts/build-icons.py`. */
import { useContext } from "react";
import { StyleSheet, Text, type StyleProp, type TextStyle } from "react-native";
import { TextStyleCtx } from "./elements";
import { Tween, turn } from "./motion";
import { colors } from "./theme";

export interface IconProps {
  /** Defaults to the size and colour set by the button around it. */
  size?: number;
  color?: string;
  filled?: boolean;
  spin?: boolean;
  style?: StyleProp<TextStyle>;
  "aria-label"?: string;
}
export type IconType = (props: IconProps) => React.JSX.Element;

const icon = (code: number): IconType => function Icon({ size, color, filled, spin, style, "aria-label": label }) {
  const around = useContext(TextStyleCtx);
  const side = size ?? around.iconSize ?? 24;
  const tint = color ?? StyleSheet.flatten(around.style)?.color ?? colors.foreground;
  const glyph = (
    <Text allowFontScaling={false} role={label ? "img" : undefined} aria-label={label} aria-hidden={!label}
      style={[styles.icon, { width: side, height: side, fontSize: side, lineHeight: side, color: tint }, filled && styles.filled, style]}>
      {String.fromCharCode(code)}
    </Text>
  );
  return spin ? <Tween ms={1000} loop style={(p) => ({ transform: turn(p) })}>{glyph}</Tween> : glyph;
};

const styles = StyleSheet.create({
  icon: { fontFamily: "Icons", fontWeight: "400", includeFontPadding: false, flexShrink: 0 },
  filled: { fontWeight: "700" },
});

export const Metronome = icon(0xf8f0);
export const AlertCircle = icon(0xe000); // error
export const ArrowDown = icon(0xe5db); // arrow_downward
export const ArrowRight = icon(0xe5c8); // arrow_forward
export const ArrowRightCircle = icon(0xeaaa); // arrow_circle_right
export const ArrowUp = icon(0xe5d8); // arrow_upward
export const ArrowUpDown = icon(0xe0c3); // swap_vert
export const AudioLines = icon(0xe1b8); // graphic_eq
export const BarChart3 = icon(0xe26b); // bar_chart
export const Bookmark = icon(0xe866); // bookmark
export const BookmarkCheck = icon(0xf457); // bookmark_check
export const BookMarked = icon(0xf53e); // book_2
export const BookOpen = icon(0xea19); // menu_book
export const BookPlus = icon(0xea20); // post_add
export const CalendarClock = icon(0xf540); // calendar_clock
export const CalendarDays = icon(0xebcc); // calendar_month
export const CalendarOff = icon(0xe615); // event_busy
export const Check = icon(0xe5ca); // check
export const CheckCircle2 = icon(0xe86c); // check_circle
export const CheckSquare = icon(0xe834); // check_box
export const ChevronDown = icon(0xe313); // keyboard_arrow_down
export const ChevronLeft = icon(0xe408); // chevron_left
export const ChevronRight = icon(0xe409); // chevron_right
export const ChevronUp = icon(0xe316); // keyboard_arrow_up
export const CircleDashed = icon(0xef4a); // circle
export const CircleDotDashed = icon(0xe39e); // adjust
export const CircleSlash = icon(0xe033); // block
export const ClipboardList = icon(0xe85d); // assignment
export const Clock = icon(0xe192); // schedule
export const Compass = icon(0xe87a); // explore
export const Copy = icon(0xe14d); // content_copy
export const Delete = icon(0xe14a); // backspace
export const Download = icon(0xe171); // download
export const EyeOff = icon(0xe8f5); // visibility_off
export const FileDown = icon(0xf17f); // file_save
export const FileSpreadsheet = icon(0xe6cf); // csv
export const FileText = icon(0xe873); // description
export const Flag = icon(0xe153); // flag
export const FolderOpen = icon(0xe2c8); // folder_open
export const GraduationCap = icon(0xe80c); // school
export const Heart = icon(0xe87d); // favorite
export const History = icon(0xe28e); // history
export const Info = icon(0xe88e); // info
export const Layers = icon(0xe53b); // layers
export const LineChart = icon(0xe6e1); // show_chart
export const Link2 = icon(0xe157); // link
export const ListChecks = icon(0xe6b1); // checklist
export const ListMusic = icon(0xe03d); // queue_music
export const ListPlus = icon(0xe03b); // playlist_add
export const Loader2 = icon(0xe9d0); // progress_activity
export const MessageCircleQuestion = icon(0xe94c); // contact_support
export const MessageSquareQuote = icon(0xf18b); // mark_chat_read
export const Mic = icon(0xe029); // mic
export const MicOff = icon(0xe02b); // mic_off
export const Minus = icon(0xe15b); // remove
export const MoreHorizontal = icon(0xe5d3); // more_horiz
export const MoreVertical = icon(0xe5d4); // more_vert
export const Music2 = icon(0xe3a1); // music_note
export const NotebookPen = icon(0xe745); // edit_note
export const NotebookText = icon(0xef42); // article
export const Pause = icon(0xe034); // pause
export const Pencil = icon(0xe150); // edit
export const Piano = icon(0xe521); // piano
export const Play = icon(0xe037); // play_arrow
export const Plus = icon(0xe145); // add
export const Printer = icon(0xe555); // print
export const RefreshCw = icon(0xe5d5); // refresh
export const RotateCcw = icon(0xe042); // replay
export const Search = icon(0xe8b6); // search
export const SearchX = icon(0xea76); // search_off
export const Settings = icon(0xe8b8); // settings
export const Shapes = icon(0xe574); // category
export const SlidersHorizontal = icon(0xe429); // tune
export const Square = icon(0xe047); // stop
export const Star = icon(0xe838); // star
export const Target = icon(0xe719); // target
export const TimerOff = icon(0xe426); // timer_off
export const Trash2 = icon(0xe872); // delete
export const TrendingUp = icon(0xe8e5); // trending_up
export const Unlink = icon(0xe16f); // link_off
export const Upload = icon(0xe2c6); // upload
export const Volume2 = icon(0xe050); // volume_up
export const VolumeX = icon(0xe04f); // volume_off
export const X = icon(0xe14c); // close
