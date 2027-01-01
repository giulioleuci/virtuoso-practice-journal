# Models offered, one file per provider

`google.json`, `anthropic.json`, `openai.json`, `openrouter.json`: named as the entries of `Provider` (`Endpoint.kt`). Edit them and rebuild; no code changes.

- `checked`: the day the figures were checked. The app shows it.
- `default`: the model proposed when the provider is chosen (none = the musician picks). `lighter`: the one suggested when the free quota ends.
- `freePerDay`, `freePerDayWithCredits` (of the whole provider): requests a day to its free models.
- `models`, in the order shown. `id`; `kind`: `newest`, `fast`, `balanced` or `strong` (`maestro.model.kind.*`); `freePerDay`: requests a day with a free key; `paid`: no free key reaches it; `usdIn`, `usdOut`: dollars per million tokens.
- `decisions` (only `openrouter.json`): the models that only choose among answers, in the same form. Listed by `GET /api/v1/models?output_modalities=decisions`.

Where the figures come from:

- Gemini prices: https://ai.google.dev/gemini-api/docs/pricing. Google publishes no table of free limits: 20 a day is what the API itself answered for `gemini-3.8-flash` (`quotaValue` of the 429), 500 for Flash-Lite is reported by users. `gemini-flash-latest` counts as the model it points to.
- https://platform.claude.com/docs/en/about-claude/models/overview
- https://developers.openai.com/api/docs/pricing
- https://openrouter.ai/docs/api/reference/limits
