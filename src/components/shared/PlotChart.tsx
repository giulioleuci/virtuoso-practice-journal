/** The line and bar charts of progress and tempo history, drawn in SVG. */
import { useState } from "react";
import { View } from "react-native";
import Svg, { Circle, Line, Path, Text } from "react-native-svg";
import { alpha, colors } from "@/ui/theme";

interface Point { x: number; y: number | null }
interface Props {
  data: Point[];
  xMax: number;
  xLabel: (x: number) => string;
  kind?: "line" | "bar";
  /** Fixed y range; otherwise fitted to the values. */
  domain?: [number, number];
  dashedGrid?: boolean;
  refY?: number;
  refX?: number;
}

/** About five whole-number ticks covering `lo`..`hi`. */
export function ticks(lo: number, hi: number): number[] {
  const raw = Math.max(1, (hi - lo) / 4), unit = 10 ** Math.floor(Math.log10(raw));
  const step = [1, 2, 2.5, 5, 10].map((m) => m * unit).find((s) => s >= raw && Number.isInteger(s))!;
  const out: number[] = [];
  for (let v = Math.floor(lo / step) * step; v < hi + step; v += step) out.push(v);
  return out;
}

/** Monotone cubic through the points: smooth, never overshooting a value. */
export function monotone(p: { x: number; y: number }[]): string {
  if (p.length < 2) return "";
  const slope = p.slice(1).map((b, i) => (b.y - p[i].y) / (b.x - p[i].x || 1));
  const tangent = p.map((_, i) => {
    const a = slope[i - 1] ?? slope[i], b = slope[i] ?? slope[i - 1];
    return a * b <= 0 ? 0 : (2 * a * b) / (a + b);
  });
  return p.slice(1).reduce((path, b, i) => {
    const a = p[i], third = (b.x - a.x) / 3;
    return `${path}C${a.x + third},${a.y + tangent[i] * third} ${b.x - third},${b.y - tangent[i + 1] * third} ${b.x},${b.y}`;
  }, `M${p[0].x},${p[0].y}`);
}

const LEFT = 34, RIGHT = 8, TOP = 8, BOTTOM = 18;

export function PlotChart({ data, xMax, xLabel, kind = "line", domain, dashedGrid, refY, refX }: Props) {
  const [{ width, height }, setSize] = useState({ width: 0, height: 0 });
  const values = data.flatMap((p) => (p.y === null ? [] : [p.y]));
  const fitted = ticks(domain?.[0] ?? Math.min(...values, refY ?? Infinity), domain?.[1] ?? Math.max(...values, refY ?? -Infinity));
  const [lo, hi] = domain ?? [fitted[0], Math.max(fitted[fitted.length - 1], fitted[0] + 1)];
  const marks = domain ? [...fitted.filter((v) => v >= lo && v < hi), hi] : fitted;
  const w = width - LEFT - RIGHT, h = height - TOP - BOTTOM;
  const slot = kind === "bar" ? w / (xMax + 1) : 0;
  const px = (x: number) => LEFT + (kind === "bar" ? slot * (x + 0.5) : xMax ? (x / xMax) * w : w / 2);
  const py = (y: number) => TOP + h - ((y - lo) / (hi - lo)) * h;
  const plotted = data.flatMap((p) => (p.y === null ? [] : [{ x: px(p.x), y: py(p.y), raw: p }]));
  // Keep the first and last label, and as many between as fit without touching.
  const every = Math.max(1, Math.ceil(64 / (w / Math.max(1, xMax))));
  const labels = Array.from({ length: xMax + 1 }, (_, x) => x).filter((x) => x === xMax || (x % every === 0 && xMax - x >= every));
  const muted = colors.mutedForeground;
  return (
    <View style={{ flex: 1 }} onLayout={(e) => setSize(e.nativeEvent.layout)}>
      {width > 0 && (
        <Svg width={width} height={height}>
          {marks.map((v) => (
            <Line key={`g${v}`} x1={LEFT} x2={LEFT + w} y1={py(v)} y2={py(v)} stroke={colors.border} strokeDasharray={dashedGrid ? "3 3" : undefined} />
          ))}
          {marks.map((v) => <Text key={`y${v}`} x={LEFT - 6} y={py(v) + 3.5} fontSize={10} fill={muted} textAnchor="end">{v}</Text>)}
          {labels.map((x) => <Text key={`x${x}`} x={px(x)} y={height - 4} fontSize={10} fill={muted} textAnchor={x === 0 ? "start" : x === xMax ? "end" : "middle"}>{xLabel(x)}</Text>)}
          {refY !== undefined && <Line x1={LEFT} x2={LEFT + w} y1={py(refY)} y2={py(refY)} stroke={muted} strokeDasharray="4 4" />}
          {refX !== undefined && <Line x1={px(refX)} x2={px(refX)} y1={TOP} y2={TOP + h} stroke={colors.primary} strokeWidth={1.5} />}
          {kind === "bar"
            ? plotted.map((p) => {
              const bar = slot * 0.8, r = Math.min(3, TOP + h - p.y);
              return <Path key={p.raw.x} fill={alpha(colors.primary, 0.7)} d={`M${p.x - bar / 2},${TOP + h}V${p.y + r}q0,${-r} ${r},${-r}h${bar - 2 * r}q${r},0 ${r},${r}V${TOP + h}Z`} />;
            })
            : <>
              <Path d={monotone(plotted)} fill="none" stroke={colors.primary} strokeWidth={2} />
              {plotted.map((p) => <Circle key={p.raw.x} cx={p.x} cy={p.y} r={2} fill={colors.background} stroke={colors.primary} strokeWidth={2} />)}
            </>}
        </Svg>
      )}
    </View>
  );
}
