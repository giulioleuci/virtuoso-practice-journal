import { cn } from "@/lib/utils";
import { Textarea as HtmlTextarea, type InputProps } from "@/ui/input";

export type TextareaProps = InputProps;

export function Textarea({ className, ...props }: TextareaProps) {
  return <HtmlTextarea className={cn("min-h-[80px] w-full rounded-t-[8px] rounded-b-none border-b-2 border-input bg-muted px-3 py-2 text-[0.8125rem] focus:border-primary focus:bg-muted/80", className)} {...props} />;
}
