import { useRef, useState } from "react";
import { setStringAsync } from "expo-clipboard";
import { toast } from "@/ui/toast";
import { Copy, Delete, Trash2 } from "@/ui/icons";
import { useI18n } from "@/lib/i18n";
import { RHYTHM_GLYPHS } from "@/domain/constants/rhythmGlyphs";
import { PageHeader } from "@/components/shared/PageHeader";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Div, Section, H2, Button as HtmlButton } from "@/ui/html";

/** Rhythm editor: build a string with Musical Rhythms glyphs (private-use characters) and copy it into any text field. */
export default function Rhythms() {
  const { t } = useI18n();
  const [text, setText] = useState("");
  const [q, setQ] = useState("");
  const area = useRef<any>(null);
  const caret = useRef<[number, number]>(undefined);
  const insert = (g: string) => {
    const [a, b] = caret.current ?? [text.length, text.length];
    setText(text.slice(0, a) + g + text.slice(b));
    caret.current = [a + g.length, a + g.length];
    requestAnimationFrame(() => { area.current?.focus(); area.current?.setSelection(a + g.length, a + g.length); });
  };
  const copy = async () => {
    try { await setStringAsync(text); toast.success(t("rhythms.copied")); }
    catch { toast.error(t("rhythms.copyFailed")); }
  };
  const needle = q.trim().toLowerCase();
  return (
    <Div>
      <PageHeader title={t("rhythms.title")} />
      <Div className="mx-auto grid max-w-160 grid-cols-1 gap-3">
        <Textarea ref={area} rows={3} value={text} onChange={(e) => setText(e.target.value)} onSelect={(e) => { caret.current = [e.target.selectionStart, e.target.selectionEnd]; }} aria-label={t("rhythms.text")} placeholder={t("rhythms.placeholder")} className="text-3xl leading-[1.6]" />
        <Div className="flex flex-wrap gap-2">
          <Button type="button" onClick={copy} disabled={!text}><Copy aria-hidden className="mr-2 h-4 w-4" />{t("rhythms.copy")}</Button>
          <Button type="button" variant="outline" onClick={() => setText([...text].slice(0, -1).join(""))} disabled={!text}><Delete aria-hidden className="mr-2 h-4 w-4" />{t("rhythms.backspace")}</Button>
          <Button type="button" variant="outline" onClick={() => setText("")} disabled={!text}><Trash2 aria-hidden className="mr-2 h-4 w-4" />{t("rhythms.clear")}</Button>
        </Div>
        <Input type="search" value={q} onChange={(e) => setQ(e.target.value)} aria-label={t("rhythms.search")} placeholder={t("rhythms.search")} />
        {RHYTHM_GLYPHS.map((c) => {
          const hits = c.glyphs.filter(([, name, key]) => !needle || name.toLowerCase().includes(needle) || key.toLowerCase() === needle);
          return hits.length > 0 && (
            <Section key={c.name} className="grid gap-2">
              <H2 className="font-serif text-xl font-semibold">{c.name}</H2>
              <Div className="flex flex-wrap gap-2">
                {hits.map(([g, name]) => (
                  <HtmlButton key={g} type="button" title={name} aria-label={name} onClick={() => insert(g)} className="flex h-20 w-18 grow items-center justify-center rounded-md border bg-card text-5xl">{g}</HtmlButton>
                ))}
              </Div>
            </Section>
          );
        })}
      </Div>
    </Div>
  );
}
