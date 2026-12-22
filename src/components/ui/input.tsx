import { cn } from "@/lib/utils";
import { Input as HtmlInput, type InputProps } from "@/ui/input";

export function Input({ className, ...props }: InputProps) {
  return <HtmlInput className={cn("h-11 w-full rounded-t-[8px] rounded-b-none border-b-2 border-input bg-muted px-3 py-2.5 text-base focus:border-primary focus:bg-muted/80 md:text-[0.8125rem]", className)} {...props} />;
}
