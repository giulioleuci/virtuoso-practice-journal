import { cn } from "@/lib/utils";
import { Label as HtmlLabel, type HtmlProps } from "@/ui/html";

export function Label({ className, ...props }: HtmlProps & { htmlFor?: string }) {
  return <HtmlLabel className={cn("block text-sm font-medium leading-none", className)} {...props} />;
}
