import type { Config } from "tailwindcss";
import tailwindcssAnimate from "tailwindcss-animate";
import plugin from "tailwindcss/plugin";

export default {
  darkMode: ["class"],
  content: ["./pages/**/*.{ts,tsx}", "./components/**/*.{ts,tsx}", "./app/**/*.{ts,tsx}", "./src/**/*.{ts,tsx}"],
  prefix: "",
  theme: {
    container: {
      center: true,
      padding: "1.5rem",
      screens: { "2xl": "1280px" },
    },
    extend: {
      fontFamily: {
        serif: ['Note', 'Rhythm', '"Cormorant Garamond"', 'Georgia', 'serif'],
        sans: ['Note', 'Rhythm', 'Atkinson Hyperlegible Next', 'system-ui', 'sans-serif'],
        numeric: ['Note', 'Rhythm', 'Manrope', 'Atkinson Hyperlegible Next', 'system-ui', 'sans-serif'],
      },
      colors: {
        border: "hsl(var(--border))",
        input: "hsl(var(--input))",
        ring: "hsl(var(--ring))",
        background: "hsl(var(--background))",
        foreground: "hsl(var(--foreground))",
        primary: {
          DEFAULT: "hsl(var(--primary))",
          foreground: "hsl(var(--primary-foreground))",
        },
        success: {
          DEFAULT: "hsl(var(--success))",
          foreground: "hsl(var(--success-foreground))",
          subtle: "hsl(var(--success-subtle))",
        },
        warning: {
          DEFAULT: "hsl(var(--warning))",
          subtle: "hsl(var(--warning-subtle))",
        },
        info: {
          DEFAULT: "hsl(var(--info))",
          subtle: "hsl(var(--info-subtle))",
        },
        secondary: {
          DEFAULT: "hsl(var(--secondary))",
          foreground: "hsl(var(--secondary-foreground))",
        },
        destructive: {
          DEFAULT: "hsl(var(--destructive))",
          foreground: "hsl(var(--destructive-foreground))",
        },
        muted: {
          DEFAULT: "hsl(var(--muted))",
          foreground: "hsl(var(--muted-foreground))",
        },
        accent: {
          DEFAULT: "hsl(var(--accent))",
          foreground: "hsl(var(--accent-foreground))",
        },
        popover: {
          DEFAULT: "hsl(var(--popover))",
          foreground: "hsl(var(--popover-foreground))",
        },
        card: {
          DEFAULT: "hsl(var(--card))",
          foreground: "hsl(var(--card-foreground))",
        },
        key: {
          terracotta: "hsl(var(--key-terracotta))",
          sage: "hsl(var(--key-sage))",
          gold: "hsl(var(--key-gold))",
          blue: "hsl(var(--key-blue))",
          plum: "hsl(var(--key-plum))",
          coral: "hsl(var(--key-coral))",
          amber: "hsl(var(--key-amber))",
          teal: "hsl(var(--key-teal))",
          indigo: "hsl(var(--key-indigo))",
          slate: "hsl(var(--key-slate))",
        },
      },
      borderRadius: {
        paper: "6px",
        lg: "var(--radius)",
        md: "calc(var(--radius) - 4px)",
        sm: "calc(var(--radius) - 6px)",
      },
      boxShadow: {
        soft: "var(--shadow-soft)",
        card: "var(--shadow-card)",
        raised: "var(--shadow-raised)",
      },
      keyframes: {
        "accordion-down": { from: { height: "0", opacity: "0" }, to: { height: "var(--radix-accordion-content-height)", opacity: "1" } },
        "accordion-up": { from: { height: "var(--radix-accordion-content-height)", opacity: "1" }, to: { height: "0", opacity: "0" } },
        "bar-grow": { from: { width: "0" } },
        "fade-in": { from: { opacity: "0", transform: "translateY(4px)" }, to: { opacity: "1", transform: "translateY(0)" } },
        // Opacity only, so the beat stays visible under reduced motion.
        "beat-flash": { from: { opacity: "1" }, to: { opacity: "0.35" } },
        // Metronome hand: one turn per beat; the duration is set inline from the tempo.
        turn: { from: { transform: "rotate(0deg)" }, to: { transform: "rotate(360deg)" } },
        // Dial ring on each beat: the bar's first beat swells slightly in the accent colour, the others only darken.
        "dial-accent": { from: { stroke: "hsl(var(--primary))", strokeWidth: "2.5", transform: "scale(1.06)" }, to: { stroke: "hsl(var(--border))", strokeWidth: "1.5", transform: "scale(1)" } },
        "dial-beat": { from: { stroke: "hsl(var(--muted-foreground) / 0.55)" }, to: { stroke: "hsl(var(--border))" } },
        // Subdivision overlay: starts transparent (no backwards fill), flashes faintly, fades out.
        "dial-subdivision": { from: { opacity: "0.3" }, to: { opacity: "0" } },
      },
      animation: {
        "accordion-down": "accordion-down 0.25s cubic-bezier(0.16, 1, 0.3, 1)",
        "accordion-up": "accordion-up 0.2s cubic-bezier(0.7, 0, 0.84, 0)",
        "bar-grow": "bar-grow 0.6s cubic-bezier(0.215, 0.61, 0.355, 1)",
        "fade-in": "fade-in 0.4s ease-out",
        "page-in": "fade-in 0.15s ease-out",
        "beat-flash": "beat-flash 0.3s ease-out forwards",
        turn: "turn 1s linear forwards",
        "dial-accent": "dial-accent 0.35s cubic-bezier(0.16, 1, 0.3, 1) forwards",
        "dial-beat": "dial-beat 0.3s ease-out forwards",
        "dial-subdivision": "dial-subdivision 0.25s ease-out forwards",
      },
    },
  },
  plugins: [
    tailwindcssAnimate,
    // Phone on a stand in landscape: little height, enough width for two columns. A variant, not a screen:
    // a raw screen would switch off the arbitrary min-[…]/max-[…] variants the whole app relies on.
    plugin(({ addVariant }) => addVariant("short-landscape", "@media (orientation: landscape) and (max-height: 500px)")),
  ],
} satisfies Config;
