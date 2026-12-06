# Accessibility

The Brekquater panel is the part of this library that people look at: the card inside Swagger UI and the standalone
page at `/brekquater/api` (both built from `index.html`, `panel.css` and `panel.js` in the jar). This page says what
we have done for accessibility, what we have checked, and what we have not.

We aim for [WCAG 2.2](https://www.w3.org/TR/WCAG22/) level AA. **The panel has not been audited by a third party and
has not been tested with a screen reader yet**, so we do not claim conformance. What follows is what we know from
reading the source and measuring the colours, as of 2026-12-06.

## What the panel does

| Area | What we did |
|---|---|
| Structure | Real headings (`h1`, `h2`, `h3`), landmarks (`header`, `nav`, `main`, `aside`, `section`), and lists. In the full dashboard the operations list is a `nav` named "Operations". |
| Keyboard | Every control is a native `button`, `select`, `input`, `a` or `summary`, so it takes focus and responds to Enter and Space with no custom key handling. |
| Focus | A 2 px outline with a 2 px offset on every focusable element, in the panel's focus colour (contrast with the background is 14.8:1 in the light theme and 6.5:1 in the dark one). |
| Names | The search boxes and the filter lists have a visually hidden label as well as a placeholder. An operation that has findings is named with its path and the number of findings ("/orders, 3 findings"). The current operation is marked with `aria-current`. |
| Score | The score ring is drawn with SVG, which is hidden from assistive technology. A visually hidden sentence says the same ("Score 72 out of 100, grade B"). |
| Colour is not the only signal | Severity chips carry the word (Blocker, Major, Minor, Info), and so do the vulnerability levels (Critical, High, Medium, Low). Grades are letters. |
| Themes | A light and a dark theme. Inside Swagger UI the panel follows Swagger UI's theme switch. The standalone page has its own switch and follows the operating system while it is set to "System" (`prefers-color-scheme`). |
| Motion | The panel has no animation or transition, so there is nothing to reduce. |
| Language and scaling | The standalone page sets `lang="en"` and a viewport that allows zooming. |

## Colour contrast

We computed the WCAG contrast ratio of every text colour pair in both themes from the stylesheet's own values. All 26
pairs pass 4.5:1: the lowest is 5.0:1 (white on the Major chip, light theme). Body text is 14.8:1 (light) and 15.1:1
(dark), and the muted text is 5.9:1 and 7.5:1.

## Known gaps

We would rather list these than hide them. Each is open for anyone to pick up.

- **Input borders are faint.** The border of the search box and the filter lists is about 1.4:1 (light) and 1.6:1
  (dark) against the page. WCAG 2.2 success criterion 1.4.11 asks for 3:1 for the edge of a control when nothing else
  marks it. The labels and the focus outline are clear, but the resting edge is not.
- **The HTTP method is missing from an operation's name.** The custom name above replaces the button's content, so a
  screen reader announces "/orders, 3 findings" and not "GET". Only operations that have findings are affected.
- **No screen reader pass.** The names and labels above are what the markup says; we have not listened to the result in
  NVDA, JAWS or VoiceOver.
- **Zoom and reflow are unchecked.** We have not verified the panel at 200% and 400% zoom or on a 320 px wide screen.
- **Live changes are not announced.** Filtering the findings changes the list, and the panel does not tell assistive
  technology how many are left.

## Tell us about a problem

If something in the panel is hard to use, open an issue at
<https://github.com/brekquater/brekquater-api-spring-boot-starter/issues> and say what you use (browser, operating
system, assistive technology) and what happened. We treat an accessibility barrier as a bug, and we will reply on the
issue.

## For contributors

- Build with native elements first, and add ARIA only where an element cannot say it.
- A new colour pair gets a contrast check in both themes before it merges (4.5:1 for text, 3:1 for the edge of a
  control and for graphics that carry meaning).
- Never rely on colour alone; add a word or a shape.
- Test with the keyboard only (Tab, Shift+Tab, Enter, Space) before you open the pull request.
