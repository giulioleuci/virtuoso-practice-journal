import { Plus, type LucideIcon } from "@/ui/icons";
import { Button } from "@/components/ui/button";
import { Div, P } from "@/ui/html";

interface Props {
  title?: string;
  hint?: string;
  icon?: LucideIcon;
  cta?: { label: string; onClick: () => void; icon?: LucideIcon };
  secondary?: { label: string; onClick: () => void };
  quote?: { text: string; author: string };
}

/** Friendly empty state with optional onboarding CTA. */
export function EmptyState({ title, hint, icon: Icon, cta, secondary, quote }: Props) {
  return (
    <Div className="w-full border-y border-border px-4 py-10 text-center">
      {quote && (
        <Div className="mb-4">
          <P className="font-serif text-xl italic leading-snug text-foreground/85">"{quote.text}"</P>
          <P className="mt-2 text-xs text-muted-foreground">{quote.author}</P>
        </Div>
      )}
      {Icon && <Icon className="mx-auto mb-3 h-7 w-7 text-muted-foreground/60" />}
      {title && <P className="font-serif text-xl font-semibold leading-snug">{title}</P>}
      {hint && <P className="mx-auto mt-2 max-w-[480px] text-sm text-muted-foreground">{hint}</P>}
      {(cta || secondary) && (
        <Div className="mt-5 flex flex-wrap items-center justify-center gap-2">
          {cta && (
            <Button onClick={cta.onClick}>
              {cta.icon ? <cta.icon /> : <Plus />} {cta.label}
            </Button>
          )}
          {secondary && <Button variant="ghost" onClick={secondary.onClick}>{secondary.label}</Button>}
        </Div>
      )}
    </Div>
  );
}
