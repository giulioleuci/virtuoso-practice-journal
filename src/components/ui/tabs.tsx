import * as React from "react";
import * as TabsPrimitive from "@radix-ui/react-tabs";

import { cn } from "@/lib/utils";

const Tabs = TabsPrimitive.Root;

// Underline tabs: on phones the columns share the width and labels wrap between words (5 labels in every language fit 280px at 11px with 8px gaps); a left-aligned row from 700px.
// With large text the row scrolls sideways instead of widening the page, so focus is drawn inside the tab.
// The active state covers Radix triggers, role="tab" buttons and router NavLinks alike.
export const underlineTabList = "mb-5 grid h-auto auto-cols-auto grid-flow-col justify-stretch gap-x-2 rounded-none bg-transparent p-0 shadow-[inset_0_-1px_0_hsl(var(--border))] max-[699px]:no-scrollbar max-[699px]:overflow-x-auto min-[700px]:flex min-[700px]:justify-start min-[700px]:gap-x-6";
export const underlineTab = "inline-flex min-h-11 flex-wrap items-center justify-center gap-x-1.5 rounded-none border-b-2 border-transparent bg-transparent px-0 pb-1.5 text-center text-[0.6875rem] font-medium min-[360px]:text-xs leading-tight text-muted-foreground shadow-none transition-colors hover:text-foreground min-[700px]:px-0 min-[700px]:text-sm data-[state=active]:border-primary data-[state=active]:bg-transparent data-[state=active]:text-primary data-[state=active]:shadow-none aria-selected:border-primary aria-selected:text-primary aria-[current=page]:border-primary aria-[current=page]:text-primary max-[699px]:-outline-offset-3 max-[699px]:focus-visible:ring-inset max-[699px]:focus-visible:ring-offset-0";

const TabsList = React.forwardRef<
  React.ElementRef<typeof TabsPrimitive.List>,
  React.ComponentPropsWithoutRef<typeof TabsPrimitive.List>
>(({ className, ...props }, ref) => (
  <TabsPrimitive.List
    ref={ref}
    className={cn(
      "inline-flex h-10 items-center justify-center rounded-md bg-muted p-1 text-muted-foreground",
      className,
    )}
    {...props}
  />
));
TabsList.displayName = TabsPrimitive.List.displayName;

const TabsTrigger = React.forwardRef<
  React.ElementRef<typeof TabsPrimitive.Trigger>,
  React.ComponentPropsWithoutRef<typeof TabsPrimitive.Trigger>
>(({ className, ...props }, ref) => (
  <TabsPrimitive.Trigger
    ref={ref}
    className={cn(
      "inline-flex items-center justify-center rounded-sm px-3 text-center leading-tight py-1.5 text-sm font-medium ring-offset-background transition-colors data-[state=active]:bg-background data-[state=active]:text-foreground data-[state=active]:shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50",
      className,
    )}
    {...props}
  />
));
TabsTrigger.displayName = TabsPrimitive.Trigger.displayName;

const TabsContent = React.forwardRef<
  React.ElementRef<typeof TabsPrimitive.Content>,
  React.ComponentPropsWithoutRef<typeof TabsPrimitive.Content>
>(({ className, ...props }, ref) => (
  <TabsPrimitive.Content
    ref={ref}
    className={cn(
      "mt-2 ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      className,
    )}
    {...props}
  />
));
TabsContent.displayName = TabsPrimitive.Content.displayName;

export { Tabs, TabsList, TabsTrigger, TabsContent };
