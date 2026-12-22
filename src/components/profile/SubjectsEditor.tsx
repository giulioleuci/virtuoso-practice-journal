import { nameTaken } from "@/lib/domain/listFilters";
import { useContext, useLayoutEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "@/ui/router";
import { useSubjects, useTechniques } from "@/presentation/hooks/useEntities";
import { getSubjectLayers, getSubjectLayerLabel } from "@/lib/domain/subjectLayers";
import type { Subject, SubjectType, Technique } from "@/domain/entities/common";
import { subjectsService } from "@/lib/services";
import { useI18n } from "@/lib/i18n";
import { COLOR_KEYS, getSubjectColor, subjectColorCss } from "@/lib/subjectColors";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { PageHeader } from "@/components/shared/PageHeader";
import { StateNotice } from "@/components/shared/StateNotice";
import { EditSection, RowButton, RowTail, rowClass } from "@/components/schedule/EditSection";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import { ChevronLeft, Plus, Trash2, ChevronRight, MoreVertical, Pencil, Check } from "@/ui/icons";
import { toast } from "@/ui/toast";
import { cn } from "@/lib/utils";
import { Div, Section, H2, Span, Ul, Li, P, Form, Button as HtmlButton, Label } from "@/ui/html";
import { Input as HtmlInput } from "@/ui/input";
import { PageScrollCtx } from "@/ui/context";
import { focusNode } from "@/ui/focus";
import { color as themeColor } from "@/ui/theme";

export function SubjectsEditor() {
  const { t } = useI18n();
  const subjects = useSubjects();
  const techniques = useTechniques();
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const listPosition = useRef(0);
  const previousId = useRef(id);
  const heading = useRef<any>(null);
  const pageScroll = useContext(PageScrollCtx);

  useLayoutEffect(() => {
    if (id !== previousId.current) {
      pageScroll.scrollTo(id ? 0 : listPosition.current);
      focusNode(heading.current);
      previousId.current = id;
    }
  }, [id, pageScroll]);

  const back = () => {
    if (location.state?.fromStudySetup) navigate(-1);
    else navigate("/study-setup", { replace: true });
  };

  if (!subjects || !techniques)
    return (
      <Div aria-label={t("common.loading")} role="status" className="space-y-4">
        <Div className="paper-skeleton h-20" />
        <Div className="paper-skeleton h-40" />
      </Div>
    );
  const subject = subjects.find((s) => String(s.id) === id);

  return (
    <Div ref={heading} tabIndex={-1} className="min-w-0 pb-8">
      {id ? (
        <>
          <Button
            variant="ghost"
            onClick={back}
            className="mb-4 min-h-11 max-w-full justify-start whitespace-normal px-0 text-left text-muted-foreground"
          >
            <ChevronLeft className="mr-2 h-4 w-4 shrink-0" aria-hidden />
            {t("nav.studySetup")}
          </Button>
          {subject ? (
            <SubjectDetail
              key={subject.id}
              subject={subject}
              all={subjects}
              techniques={techniques.filter((tech) => tech.subjectId === subject.id)}
              onDeleted={() => navigate("/study-setup", { replace: true })}
            />
          ) : (
            <StateNotice>{t("subjects.notFound")}</StateNotice>
          )}
        </>
      ) : (
        <>
          <PageHeader title={t("nav.studySetup")}  />
          <Div className="space-y-8">
            <SubjectGroup
              title={t("onb.subjects.instruments")}
              addLabel={t("onb.subjects.addInstrument")}
              type="instrument"
              items={subjects.filter((s) => s.type === "instrument")}
              techniques={techniques}
              all={subjects}
              onOpen={() => {
                listPosition.current = pageScroll.offset();
              }}
            />
            <SubjectGroup
              title={t(subjects.some(s => s.type === "composition" || s.type === "other") ? "reps.otherSubjects" : "onb.subjects.theory")}
              addLabel={t("onb.subjects.addTheory")}
              type="theory"
              items={subjects.filter((s) => s.type !== "instrument")}
              techniques={techniques}
              all={subjects}
              onOpen={() => {
                listPosition.current = pageScroll.offset();
              }}
            />
          </Div>
        </>
      )}
    </Div>
  );
}

function SubjectGroup({
  title,
  addLabel,
  type,
  items,
  techniques,
  all,
  onOpen,
}: {
  title: string;
  addLabel: string;
  type: SubjectType;
  items: Subject[];
  techniques: Technique[];
  all: Subject[];
  onOpen: () => void;
}) {
  const { t } = useI18n();
  const navigate = useNavigate();
  const [adding, setAdding] = useState(false);

  const submit = async (name: string) => {
    if (nameTaken(all, name))
      throw new Error(t("errors.subjectExists"));
    const id = await subjectsService.create(name, type);
    onOpen();
    navigate(`/study-setup/${id}`, { state: { fromStudySetup: true } });
  };

  return (
    <Section aria-label={title}>
      <H2 className="mb-2 flex items-center justify-between font-serif text-2xl font-semibold">
        {title}
        <Span className="font-numeric text-sm font-normal text-muted-foreground">{items.length}</Span>
      </H2>
      <Ul className="border-b border-border">
        {items.map((subject) => (
          <Li key={subject.id}>
            <Link to={`/study-setup/${subject.id}`} state={{ fromStudySetup: true }} onClick={onOpen} className={cn(rowClass, "min-h-18")}>
              <Span className="h-3 w-3 shrink-0 rounded-full" style={{ backgroundColor: subjectColorCss(subject.color, subject.type, subject.customColor) }} aria-hidden />
              <Span className="min-w-0 flex-1">
                <Span className="block wrap-break-word font-serif text-xl leading-snug">{subject.name}</Span>
                <Span className="mt-0.5 block text-xs text-muted-foreground">
                  {t("subjects.layers")}: <Span className="font-numeric">{getSubjectLayers(subject).length}</Span> · {t("subjects.techniques")}: <Span className="font-numeric">{techniques.filter((tech) => tech.subjectId === subject.id).length}</Span> · {t("reps.modifiers")}: <Span className="font-numeric">{subject.practiceModifiers?.length ?? 0}</Span>
                </Span>
              </Span>
              <RowTail icon={ChevronRight} />
            </Link>
          </Li>
        ))}
      </Ul>
      {!items.length && <P className="py-3 text-sm text-muted-foreground">{t("common.noneDefinedYet")}</P>}
      <Div>
        {adding ? (
          <InlineEdit label={addLabel} onSave={submit} onCancel={() => setAdding(false)} adding />
        ) : (
          <RowButton label={addLabel} icon={Plus} className="border-t-0" onClick={() => setAdding(true)} />
        )}
      </Div>
    </Section>
  );
}

function InlineEdit({
  value = "",
  label,
  onSave,
  onCancel,
  adding = false,
  maxLength,
}: {
  value?: string;
  label: string;
  onSave: (value: string) => Promise<void>;
  onCancel?: () => void;
  adding?: boolean;
  maxLength?: number;
}) {
  const { t } = useI18n();
  const [draft, setDraft] = useState(value);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  return (
    <Form
      className="space-y-3 py-2"
      onSubmit={async (event) => {
        event.preventDefault();
        if (!draft.trim() || saving) return;
        setSaving(true);
        setError("");
        try {
          await onSave(draft.trim());
        } catch (cause) {
          setError(
            cause instanceof Error && cause.message === t("errors.subjectExists")
              ? cause.message
              : t("errors.couldNotSave")
          );
        } finally {
          setSaving(false);
        }
      }}
    >
      <Input
        autoFocus
        aria-label={label}
        value={draft}
        maxLength={maxLength}
        disabled={saving}
        onChange={(e) => setDraft(e.target.value)}
        onKeyDown={(e) => {
          if (e.key === "Escape" && !saving) onCancel?.();
        }}
        className="h-12"
      />
      {error && (
        <P role="alert" className="text-sm text-destructive">
          {error}
        </P>
      )}
      <Div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={saving || !draft.trim()} className="min-h-11">
          {saving ? t("common.loading") : adding ? t("common.add") : t("common.save")}
        </Button>
        {onCancel && <Button type="button" variant="ghost" disabled={saving} onClick={onCancel} className="min-h-11">
          {t("common.cancel")}
        </Button>}
      </Div>
    </Form>
  );
}

function OptionRow({
  label,
  onSave,
  onRemove,
  disabled,
}: {
  label: string;
  onSave: (value: string) => Promise<void>;
  onRemove: () => void;
  disabled: boolean;
}) {
  const { t } = useI18n();
  const [editing, setEditing] = useState(false);
  return (
    <Li className="border-b border-border">
      {editing ? (
        <InlineEdit
          value={label}
          label={t("common.name")}
          onSave={async (value) => {
            await onSave(value);
            setEditing(false);
          }}
          onCancel={() => setEditing(false)}
        />
      ) : (
        <Div className="flex items-center gap-2">
          <HtmlButton
            disabled={disabled}
            onClick={() => setEditing(true)}
            className="flex min-h-12 min-w-0 flex-1 items-center gap-2 wrap-anywhere rounded-md py-3 text-left text-base hover:bg-accent/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50"
          >
            <Span className="min-w-0">{label}</Span>
            <Pencil className="h-3.5 w-3.5 shrink-0 text-muted-foreground" aria-hidden />
          </HtmlButton>
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button
                variant="ghost"
                size="icon"
                disabled={disabled}
                className="h-11 w-11 shrink-0"
                aria-label={`${t("common.more")}: ${label}`}
              >
                <MoreVertical className="h-5 w-5" />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end">
              <DropdownMenuItem
                className="min-h-11 text-destructive focus:text-destructive"
                onSelect={onRemove}
              >
                <Trash2 className="mr-2 h-4 w-4" aria-hidden />
                {t("common.remove")}
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </Div>
      )}
    </Li>
  );
}

function SubjectDetail({
  subject,
  all,
  techniques,
  onDeleted,
}: {
  subject: Subject;
  all: Subject[];
  techniques: Technique[];
  onDeleted: () => void;
}) {
  const { t } = useI18n();
  const [addingLayer, setAddingLayer] = useState(false);
  const [addingModifier, setAddingModifier] = useState(false);
  const [addingTechnique, setAddingTechnique] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const layers = getSubjectLayers(subject);
  const modifiers = subject.practiceModifiers ?? [];
  const layerLabel = (layer: string) => getSubjectLayerLabel(subject, layer, t);
  const dotColor = subjectColorCss(subject.color, subject.type, subject.customColor);
  const id = subject.id!;

  const update = async (action: () => Promise<void>) => {
    setSaving(true);
    setError("");
    try {
      await action();
    } catch {
      setError(t("errors.couldNotSave"));
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader title={subject.name} />
      {error && (
        <StateNotice tone="error" className="mb-4">
          {error}
        </StateNotice>
      )}
      <Div className="border-b border-border">
        <EditSection label={t("common.name")} title={t("subjects.editSubjectName")} summary={subject.name}>
          <InlineEdit
            label={t("subjects.editSubjectName")}
            value={subject.name}
            onSave={async (name) => {
              if (nameTaken(all, name, id))
                throw new Error(t("errors.subjectExists"));
              await subjectsService.rename(id, name);
            }}
          />
        </EditSection>
        <EditSection label={`${t("subjects.layers")} · ${layers.length}`} title={t("subjects.layers")}
          summary={<Span className="line-clamp-2">{layers.length ? layers.map(layerLabel).join(", ") : t("subjects.layersHint")}</Span>}>
          <P className="text-sm text-muted-foreground">{t("subjects.layersHelp")}</P>
          <Ul>
            {layers.map((layer) => (
              <OptionRow key={layer} label={layerLabel(layer)} disabled={saving}
                onSave={(name) => subjectsService.renameLayer(id, layer, name)}
                onRemove={() => void update(() => subjectsService.removeLayer(id, layer))} />
            ))}
          </Ul>
          {addingLayer ? (
            <InlineEdit label={t("subjects.addLayer")} adding onCancel={() => setAddingLayer(false)}
              onSave={async (name) => { await subjectsService.addLayer(id, name); setAddingLayer(false); }} />
          ) : (
            <Button variant="outline" className="min-h-11" onClick={() => setAddingLayer(true)}><Plus aria-hidden />{t("subjects.addLayer")}</Button>
          )}
        </EditSection>
        <EditSection label={`${t("subjects.techniques")} · ${techniques.length}`} title={t("subjects.techniques")}
          summary={<Span className="line-clamp-2">{techniques.length ? techniques.map((tech) => tech.name).join(", ") : t("subjects.techniquesHint")}</Span>}>
          {!techniques.length && <P className="text-sm text-muted-foreground">{t("subjects.techniquesHint")}</P>}
          <Ul>
            {techniques.map((tech) => (
              <OptionRow key={tech.id} label={tech.name} disabled={saving}
                onSave={(name) => subjectsService.renameTechnique(tech.id, name)}
                onRemove={() => void update(() => subjectsService.removeTechnique(tech.id))} />
            ))}
          </Ul>
          {addingTechnique ? (
            <InlineEdit label={t("subjects.addTechnique")} adding onCancel={() => setAddingTechnique(false)}
              onSave={async (name) => {
                if (!nameTaken(techniques, name))
                  await subjectsService.addTechnique(id, name);
                setAddingTechnique(false);
              }} />
          ) : (
            <Button variant="outline" className="min-h-11" onClick={() => setAddingTechnique(true)}><Plus aria-hidden />{t("subjects.addTechnique")}</Button>
          )}
        </EditSection>
        <EditSection label={`${t("reps.modifiers")} · ${modifiers.length}`} title={t("reps.modifiers")}
          summary={<Span className="line-clamp-2">{modifiers.length ? modifiers.join(", ") : t("reps.modifierHint")}</Span>}>
          <P className="text-sm text-muted-foreground">{t("reps.modifierHint")}</P>
          <Ul>
            {modifiers.map((name) => <OptionRow key={name} label={name} disabled={saving}
              onSave={(value) => subjectsService.setPracticeModifiers(id, modifiers.map((modifier) => modifier === name ? value : modifier))}
              onRemove={() => void update(() => subjectsService.setPracticeModifiers(id, modifiers.filter((modifier) => modifier !== name)))} />)}
          </Ul>
          {addingModifier ? <InlineEdit label={t("reps.addModifier")} adding maxLength={120} onCancel={() => setAddingModifier(false)} onSave={async (name) => {
            await subjectsService.setPracticeModifiers(id, [...modifiers, name]);
            setAddingModifier(false);
          }} /> : <Button variant="outline" className="min-h-11" onClick={() => setAddingModifier(true)}><Plus />{t("reps.addModifier")}</Button>}
        </EditSection>
        <EditSection label={t("subjects.appearance")}
          summary={<Span className="flex items-center gap-2"><Span className="h-3 w-3 shrink-0 rounded-full" style={{ backgroundColor: dotColor }} aria-hidden />{subject.customColor ?? t(`subjects.color.${getSubjectColor(subject.color, subject.type)}`)}</Span>}>
          <P className="text-sm text-muted-foreground">{t("subjects.colorLabel")}</P>
          <Div className="grid max-w-sm grid-cols-4 gap-3 min-[380px]:grid-cols-5">
            {COLOR_KEYS.map((color) => {
              const selected = !subject.customColor && getSubjectColor(subject.color, subject.type) === color;
              return (
                <HtmlButton key={color} disabled={saving} onClick={() => void update(() => subjectsService.setColor(id, color))}
                  className={cn("flex h-12 w-12 items-center justify-center rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 disabled:opacity-50", selected && "ring-2 ring-foreground ring-offset-2 ring-offset-background")}
                  style={{ backgroundColor: themeColor(`key-${color}`) }} aria-label={t(`subjects.color.${color}`)} aria-pressed={selected}>
                  {selected && <Check className="h-5 w-5 text-white" aria-hidden />}
                </HtmlButton>
              );
            })}
          </Div>
          <Label className="flex min-h-12 items-center gap-3 text-sm">
            <Span aria-hidden className="h-12 w-12 rounded border border-border" style={{ backgroundColor: dotColor }} />
            <HtmlInput key={subject.customColor ?? ""} disabled={saving} defaultValue={subject.customColor ?? ""} placeholder="#a0522d" maxLength={7}
              onBlur={(e) => { const hex = e.target.value.trim().toLowerCase(); if (/^#[0-9a-f]{6}$/.test(hex) && hex !== subject.customColor) void update(() => subjectsService.setCustomColor(id, hex)); }}
              className="h-12 w-28 rounded border border-border bg-card px-2" />
            {t("subjects.customColor")}
          </Label>
          {subject.customColor && <Button variant="ghost" disabled={saving} className="min-h-11" onClick={() => void update(() => subjectsService.setCustomColor(id, undefined))}>{t("common.reset")}</Button>}
        </EditSection>
      </Div>
      <Div className="mt-8 border-b border-border">
        <RowButton label={t("subjects.deleteSubject")} icon={Trash2} destructive disabled={saving} onClick={() => setConfirmDelete(true)} />
      </Div>
      <AlertDialog
        open={confirmDelete}
        onOpenChange={(open) => {
          if (!saving) setConfirmDelete(open);
        }}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{t("dialog.deleteSubject", { name: subject.name })}</AlertDialogTitle>
            <AlertDialogDescription>{t("dialog.deleteSubjectDesc")}</AlertDialogDescription>
          </AlertDialogHeader>
          {error && (
            <P role="alert" className="text-sm text-destructive">
              {error}
            </P>
          )}
          <AlertDialogFooter>
            <AlertDialogCancel disabled={saving} className="min-h-11">{t("common.cancel")}</AlertDialogCancel>
            <Button
              disabled={saving}
              variant="destructive"
              className="min-h-11"
              onClick={() =>
                void update(async () => {
                  await subjectsService.remove(id);
                  toast.success(t("toast.subjectDeleted"));
                  onDeleted();
                })
              }
            >
              {saving ? t("common.loading") : t("common.delete")}
            </Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </>
  );
}
