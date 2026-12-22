import { Component, type ReactNode } from "react";
import { reloadAppAsync } from "expo";
import { I18nContext, browserLang, translate, type I18nContextValue } from "@/lib/i18n";
import { Button } from "@/components/ui/button";
import { Div, H2, P, Details, Summary } from "@/ui/html";

interface Props { children: ReactNode; /** Render inside the page instead of full screen. */ inline?: boolean; /** Clears the error when it changes (e.g. the route). */ resetKey?: string }
interface State { error: Error | null }

/** Catches render and read errors and offers a recovery action. Stored data is untouched. */
export class ErrorBoundary extends Component<Props, State> {
  static contextType = I18nContext;
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidUpdate(prev: Props) {
    if (this.state.error && prev.resetKey !== this.props.resetKey) this.setState({ error: null });
  }

  reset = () => this.setState({ error: null });

  render() {
    const { error } = this.state;
    if (!error) return this.props.children;
    // The root boundary sits outside the i18n provider, so it falls back to the browser language.
    const context = this.context as I18nContextValue | null;
    const t = context?.t ?? ((key: string) => translate(browserLang(), key));
    return (
      <Div role="alert" className={this.props.inline ? "py-16" : "flex min-h-screen items-center justify-center px-6"}>
        <Div className="mx-auto w-full max-w-md space-y-3 text-center">
          <H2 className="font-serif text-3xl font-semibold">{t("states.errorTitle")}</H2>
          <P className="text-sm text-muted-foreground">{t("states.errorBody")}</P>
          <Details className="text-left text-xs text-muted-foreground">
            <Summary className="min-h-11 cursor-pointer py-3 text-center">{t("states.details")}</Summary>
            <P className="mt-2 wrap-break-word font-mono">{error.message || String(error)}</P>
          </Details>
          <Div className="flex flex-wrap justify-center gap-2 pt-2">
            <Button variant="outline" onClick={this.reset}>{t("states.retry")}</Button>
            <Button onClick={() => void reloadAppAsync()}>{t("states.reload")}</Button>
          </Div>
        </Div>
      </Div>
    );
  }
}
