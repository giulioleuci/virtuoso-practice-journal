# Models offered, one file per provider

`google.json`, `openrouter.json`: named as the entries of `Provider` (`Endpoint.kt`). Edit them and rebuild; no code changes.

- `suggested.json`: for each job (`main`, `score`, `quick`) the `provider:model` the app may pick for **Suggested**, the best for its price first. One strict order, no ties; the spare is picked from `main` (from `score` for pages) and from `quick`, free ones only. Every id is in the catalog of its provider, and each job keeps a free one (`MaestroTest` checks).
- `checked`: the day the figures were checked. The app shows it.
- `default`: the model proposed when the provider is chosen (none = the musician picks). `lighter`: the one suggested when the free quota ends.
- `freePerDay`, `freePerDayWithCredits` (of the whole provider): requests a day to its free models.
- `models`, in the order shown. `id`; `kind`: `newest`, `fast`, `balanced` or `strong` (`maestro.model.kind.*`); `freePerDay`: requests a day with a free key; `paid`: no free key reaches it; `usdIn`, `usdOut`: dollars per million tokens, what the estimates of cost use (OpenRouter also says the cost of each request, which is what gets counted).
- `decisions`: the models that only choose among answers, in the same form. OpenRouter lists them with `GET /api/v1/models?output_modalities=decisions`; Google's are the ones with `decision` in the name (https://aistudio.google.com/docs/decisions). A provider with one alone has it preselected.

Where the figures come from:

- Gemini prices: https://ai.google.dev/gemini-api/docs/pricing. Google publishes no table of free limits: 20 a day is what the API itself answered for `gemini-3.8-flash` (`quotaValue` of the 429), 500 for Flash-Lite is reported by users. `gemini-flash-latest` counts as the model it points to.
- Gemini Decision 2: $0.10 per million tokens in; free tier 10,000 requests a day (https://aistudio.google.com/docs/rate-limits).
- https://openrouter.ai/docs/api/reference/limits

## How the ranking was made (2027-01-01)

Each candidate answered the app's own requests (advice, homework, two texts to suggest from, an analysis, eight sessions told, five pages of the Villa-Lobos Prelude 1, 132 bars), and the app's checks read the answers. Decision models went through the quick flows of the app. Providers that keep or train on what they are sent were left out, as the app leaves them out (`data_collection: deny`).

- Texts: GPT-6 Luna, Claude Haiku 5.5 and DeepSeek Flash were right on nearly all for a tenth or two of a cent a request. Claude Sonnet 5.5 writes the best advice at some twenty times that price.
- Scores: tried on six (five printed with LilyPond without bar numbers, then turned and blurred like photographs, and the Villa-Lobos scan). Bars exactly right: Gemini 4 Neon 6 of 6 (14 cents a score), Gemini Helium 12 of 13 (free with a Google key, 20 a day; 4 to 10 cents on OpenRouter, first there once paying is allowed, as it has no daily limit), Gemini 4 Hydrogen 4 of 6 and three to eight minutes each on the free tier, so it is left out, GPT-6 Luna 4 of 18 (a fifth of a cent). Below these, one scan each: GPT-6.1 Terra 132 bars of 132, Gemini 3.8 Flash 131, Sonnet 130, Flash-Lite 177, last and there only because it is free. No free model of OpenRouter reads images.
- Decisions: 88 cases in Italian and English through the app's flows (which material, a session told, homework to plan), right and wrong answers out of those given. Perplexity's Decider (v1.2 today, paid) 77 and 3, Liquid d1.3 67 and 2, Gemini Decision 2 69 and 9 (free with a Google key), Jev 67 and 7, GPT-6 Luna Decisions 53 and 5. Nemotron 8b was wrong 15 times and is out; so are Perplexity's free deciders, which end on 2027-01-08. The thresholds in `Decide.kt` came from Perplexity's Decider Flash. On 2027-01-01 the question on the quality of a result took the words of the app and was tried on 20 more sentences with Gemini Decision 2 alone: 19 right, 1 left to the main model, none wrong (12, 8 and none before).
- Free was slow or busy the same day: Gemini 3.8 Flash answered 503 or took over two minutes, and OpenRouter's free models gave 429 once the daily quota was used.
