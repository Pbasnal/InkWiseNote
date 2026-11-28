import { useState, type ReactNode } from "react";

type IconName =
  | "pen"
  | "highlighter"
  | "eraser"
  | "undo"
  | "redo"
  | "layers"
  | "more"
  | "chevron"
  | "search"
  | "sparkle";

function Icon({ name, size = 18 }: { name: IconName; size?: number }) {
  const paths: Record<IconName, ReactNode> = {
    pen: (
      <>
        <path d="m14.7 5.3 4 4M3 21l3.8-1 12.6-12.6a2.8 2.8 0 0 0-4-4L2.8 16 2 21.2 3 21Z" />
        <path d="m13.5 5.5 5 5" />
      </>
    ),
    highlighter: (
      <>
        <path d="m9 11 6-6 4 4-6 6-4-4Z" />
        <path d="m9 11-5.5 5.5 4 4L13 15M3 21h10" />
      </>
    ),
    eraser: (
      <>
        <path d="m7.5 19.5-4-4L14 5a2.8 2.8 0 0 1 4 4L7.5 19.5Z" />
        <path d="m11 8 5 5M7.5 19.5H21" />
      </>
    ),
    undo: <path d="M9 8 4 12l5 4M5 12h8a6 6 0 0 1 6 6" />,
    redo: <path d="m15 8 5 4-5 4m4-4h-8a6 6 0 0 0-6 6" />,
    layers: (
      <>
        <path d="m12 3 9 5-9 5-9-5 9-5Z" />
        <path d="m3 12 9 5 9-5M3 16l9 5 9-5" />
      </>
    ),
    more: (
      <>
        <circle cx="5" cy="12" r="1" fill="currentColor" stroke="none" />
        <circle cx="12" cy="12" r="1" fill="currentColor" stroke="none" />
        <circle cx="19" cy="12" r="1" fill="currentColor" stroke="none" />
      </>
    ),
    chevron: <path d="m9 18 6-6-6-6" />,
    search: (
      <>
        <circle cx="11" cy="11" r="7" />
        <path d="m20 20-4-4" />
      </>
    ),
    sparkle: (
      <>
        <path d="M12 3c.7 4.3 2.7 6.3 7 7-4.3.7-6.3 2.7-7 7-.7-4.3-2.7-6.3-7-7 4.3-.7 6.3-2.7 7-7Z" />
        <path d="M19 3v4M21 5h-4" />
      </>
    ),
  };

  return (
    <svg
      aria-hidden="true"
      className="icon"
      fill="none"
      height={size}
      viewBox="0 0 24 24"
      width={size}
    >
      {paths[name]}
    </svg>
  );
}

function ToolButton({
  active = false,
  icon,
  label,
  onClick,
}: {
  active?: boolean;
  icon: IconName;
  label: string;
  onClick?: () => void;
}) {
  return (
    <button
      aria-label={label}
      className={`tool-button ${active ? "active" : ""}`}
      onClick={onClick}
      title={label}
      type="button"
    >
      <Icon name={icon} />
    </button>
  );
}

const relatedNotes = [
  {
    color: "cyan",
    date: "NOV 12",
    match: "82%",
    snippet: (
      <>
        Define the <mark>beta timeline</mark> before we begin user interviews.
        Keep the first release focused.
      </>
    ),
    tag: "Planning",
    title: "Q4 Product Session",
  },
  {
    color: "lavender",
    date: "OCT 28",
    match: "76%",
    snippet: (
      <>
        The <mark>feedback loop</mark> should feel natural, not like another
        reporting task.
      </>
    ),
    tag: "Research",
    title: "User Insights",
  },
  {
    color: "peach",
    date: "SEP 09",
    match: "64%",
    snippet: (
      <>
        Explore a small <mark>template gallery</mark> with just enough structure
        to get started.
      </>
    ),
    tag: "Ideas",
    title: "Workshop Notes",
  },
];

export default function App() {
  const [activeTool, setActiveTool] = useState<IconName>("pen");
  const [deckOpen, setDeckOpen] = useState(true);
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <main className="app-shell">
      <div className="ambient ambient-one" />
      <div className="ambient ambient-two" />

      <section className={`tablet-frame ${deckOpen ? "deck-is-open" : ""}`}>
        <header className="topbar">
          <div className="brand" aria-label="Context Canvas">
            <span className="brand-mark">
              <Icon name="sparkle" size={16} />
            </span>
            <span className="brand-name">Context Canvas</span>
            <span className="document-state">Saved</span>
          </div>

          <div className="floating-tools" aria-label="Drawing tools">
            <div className="tool-group">
              {(["pen", "highlighter", "eraser"] as IconName[]).map((tool) => (
                <ToolButton
                  active={activeTool === tool}
                  icon={tool}
                  key={tool}
                  label={`Select ${tool}`}
                  onClick={() => setActiveTool(tool)}
                />
              ))}
            </div>
            <span className="toolbar-rule" />
            <div className="tool-group">
              <ToolButton icon="undo" label="Undo" />
              <ToolButton icon="redo" label="Redo" />
            </div>
          </div>

          <div className="topbar-actions">
            <button
              aria-expanded={deckOpen}
              className={`related-toggle ${deckOpen ? "active" : ""}`}
              onClick={() => setDeckOpen((current) => !current)}
              type="button"
            >
              <Icon name="layers" size={17} />
              <span>Related Notes</span>
              <span className="match-pill">82%</span>
            </button>
            <div className="menu-wrap">
              <ToolButton
                icon="more"
                label="More options"
                onClick={() => setMenuOpen((current) => !current)}
              />
              {menuOpen && (
                <div className="compact-menu">
                  <button type="button">Page settings</button>
                  <button type="button">Export canvas</button>
                  <button type="button">Search all notes</button>
                </div>
              )}
            </div>
          </div>
        </header>

        <div className="workspace">
          <div className="canvas-viewport">
            <div className="page-meta">
              <span>Roadmap.canvas</span>
              <span>4 of 8</span>
            </div>

            <article className="note-page">
              <div className="paper-pin" />
              <div className="handwritten title-box">
                <span>Project Roadmap</span>
                <span className="title-squiggle" />
              </div>

              <div className="handwritten note-content">
                <div className="note-date">MONDAY, NOVEMBER 18</div>
                <div className="note-section">
                  <div className="section-label">Next up</div>
                  <div className="note-row">
                    <span className="hand-dot filled" />
                    <span>
                      Refine the onboarding flow with a clearer first step
                    </span>
                  </div>
                  <div className="note-row">
                    <span className="hand-dot" />
                    <span>
                      Confirm the{" "}
                      <span className="keyword-linked">beta timeline</span> with
                      the team
                    </span>
                  </div>
                  <div className="note-row">
                    <span className="hand-dot" />
                    <span>Prepare 5 prompts for early user interviews</span>
                  </div>
                </div>

                <div className="note-divider" />

                <div className="note-section">
                  <div className="section-label">Things to remember</div>
                  <div className="arrow-note">
                    <span className="hand-arrow">↳</span>
                    Keep scope intentionally small. We can learn more from one
                    complete loop than three partial ones.
                  </div>
                </div>

                <div className="ideas-block">
                  <span className="ideas-tag">#Ideas</span>
                  <div className="ideas-copy">
                    A visual template gallery that grows from the patterns in
                    our own notes — not generic presets.
                  </div>
                  <span className="sketch-star">✦</span>
                </div>
              </div>

              <div className="page-footer">
                <span>CC</span>
                <span>01</span>
              </div>
            </article>

            <div className="zoom-control" aria-label="Canvas zoom">
              <button type="button">−</button>
              <span>84%</span>
              <button type="button">+</button>
            </div>
          </div>

          <aside className={`context-deck ${deckOpen ? "open" : ""}`}>
            <div className="deck-topline">
              <button
                aria-label="Close context deck"
                className="collapse-button"
                onClick={() => setDeckOpen(false)}
                type="button"
              >
                <Icon name="chevron" size={17} />
              </button>
              <div>
                <div className="deck-eyebrow">CONTEXT DECK</div>
                <div className="deck-title">Related notes</div>
              </div>
              <button aria-label="Search related notes" className="search-button" type="button">
                <Icon name="search" size={17} />
              </button>
            </div>

            <div className="deck-summary">
              <span className="pulse-dot" />
              Found from words on this page
            </div>

            <div className="cards">
              {relatedNotes.map((note, index) => (
                <button
                  className={`context-card ${note.color} ${index === 0 ? "connected-card" : ""}`}
                  key={note.title}
                  type="button"
                >
                  <div className="card-top">
                    <span className="card-date">{note.date}</span>
                    <span className="card-match">{note.match} Match</span>
                  </div>
                  <div className="card-title">{note.title}</div>
                  <div className="handwritten card-snippet">{note.snippet}</div>
                  <div className="card-bottom">
                    <span className="card-tag">{note.tag}</span>
                    <span className="open-note">
                      Open <span>↗</span>
                    </span>
                  </div>
                </button>
              ))}
            </div>

            <button className="show-more" type="button">
              Show 4 more connections
              <span>⌄</span>
            </button>
          </aside>

          {deckOpen && (
            <svg
              aria-hidden="true"
              className="context-connector"
              preserveAspectRatio="none"
              viewBox="0 0 1000 700"
            >
              <path d="M540 258 C675 258 680 222 790 222" />
              <circle cx="540" cy="258" r="4" />
              <circle cx="790" cy="222" r="4" />
            </svg>
          )}
        </div>
      </section>
    </main>
  );
}
