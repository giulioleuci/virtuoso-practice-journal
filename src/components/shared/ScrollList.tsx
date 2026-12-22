import { useRef, useState, type ReactNode } from "react";
import { ChevronDown, ChevronUp } from "@/ui/icons";
import { cn } from "@/lib/utils";
import { Div } from "@/ui/html";
import { ScrollView } from "react-native";

/** Keep the scroll cues outside the viewport so they never cover an option. */
export function ScrollList({ children, className }: { children: ReactNode; className?: string; /** Web only: keyboard scrolling. */ focusable?: boolean }) {
  const sizes = useRef({ top: 0, view: 0, content: 0 });
  const [edges, setEdges] = useState({ above: false, below: false });
  const measure = (next: Partial<typeof sizes.current>) => {
    const { top, view, content } = Object.assign(sizes.current, next);
    const above = top > 1, below = top + view < content - 1;
    setEdges((old) => old.above === above && old.below === below ? old : { above, below });
  };
  const cued = edges.above || edges.below;
  return <Div className="min-h-0">
    <Div aria-hidden="true" data-scroll-cue="above" className={cn(cued ? "flex h-5 items-center justify-center text-primary" : "hidden", !edges.above && "opacity-0")}><ChevronUp className="h-4 w-4" /></Div>
    <ScrollView nestedScrollEnabled keyboardShouldPersistTaps="handled" scrollEventThrottle={32} className={cn("max-h-64 grow-0", className)}
      onScroll={(e) => measure({ top: e.nativeEvent.contentOffset.y })}
      onLayout={(e) => measure({ view: e.nativeEvent.layout.height })}
      onContentSizeChange={(_, content) => measure({ content })}>
      <Div>{children}</Div>
    </ScrollView>
    <Div aria-hidden="true" data-scroll-cue="below" className={cn(cued ? "flex h-5 items-center justify-center text-primary" : "hidden", !edges.below && "opacity-0")}><ChevronDown className="h-4 w-4" /></Div>
  </Div>;
}
