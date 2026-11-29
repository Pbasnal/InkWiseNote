import { useState, type ReactNode } from "react";
import { useNavigate } from "react-router";

type IconName =
  | "archive"
  | "search"
  | "bookmark"
  | "folder"
  | "book"
  | "page"
  | "more"
  | "settings"
  | "plus"
  | "theme"
  | "link"
  | "edit"
  | "trash"
  | "flask"
  | "close"
  | "menu"
  | "chevron";

type Notebook = {
  id: number;
  title: string;
  pages: number;
  updated: string;
  color: string;
  motif: "plain" | "grid" | "line" | "sun";
};

const initialNotebooks: Notebook[] = [
  { id: 1, title: "Field Notes", pages: 24, updated: "Today", color: "ochre", motif: "plain" },
  { id: 2, title: "Product Thinking", pages: 18, updated: "Yesterday", color: "ink", motif: "grid" },
  { id: 3, title: "Florence, May", pages: 42, updated: "Oct 12", color: "clay", motif: "sun" },
  { id: 4, title: "Reading Journal", pages: 31, updated: "Oct 8", color: "sage", motif: "line" },
  { id: 5, title: "Studio Archive", pages: 12, updated: "Sep 29", color: "parchment", motif: "grid" },
  { id: 6, title: "Loose Ideas", pages: 7, updated: "Sep 21", color: "plum", motif: "plain" },
];

const paths: Record<IconName, ReactNode> = {
  archive: (
    <>
      <path d="M6.5 5.5h11v14h-11z" />
      <path d="M9 5.5v14M12 8.5h3" />
    </>
  ),
  search: <><circle cx="10.5" cy="10.5" r="6.5" /><path d="m16 16 4.5 4.5" /></>,
  bookmark: <><path d="M6 4h12v16l-6-3.5L6 20z" /><path d="M9 8h6M9 11h4" /></>,
  folder: <path d="M3.5 7.5h6l2-2h9v13h-17z" />,
  book: <><path d="M5 4.5h11.5A2.5 2.5 0 0 1 19 7v13H7.5A2.5 2.5 0 0 1 5 17.5z" /><path d="M8 4.5v15" /></>,
  page: <><path d="M6 3.5h9l3 3v14H6z" /><path d="M9 10h6M9 13h6M9 16h4M15 3.5v3h3" /></>,
  more: <><circle cx="5" cy="12" r="1.2" fill="currentColor" stroke="none" /><circle cx="12" cy="12" r="1.2" fill="currentColor" stroke="none" /><circle cx="19" cy="12" r="1.2" fill="currentColor" stroke="none" /></>,
  settings: <><circle cx="12" cy="12" r="3" /><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M18.4 5.6 17 7M7 17l-1.4 1.4" /></>,
  plus: <path d="M12 5v14M5 12h14" />,
  theme: <path d="M19.5 15.2A8 8 0 0 1 8.8 4.5 8 8 0 1 0 19.5 15.2Z" />,
  link: <><path d="m9.5 14.5-1 1a3 3 0 0 1-4.2-4.2l3-3a3 3 0 0 1 4.2 0" /><path d="m14.5 9.5 1-1a3 3 0 0 1 4.2 4.2l-3 3a3 3 0 0 1-4.2 0M9 12h6" /></>,
  edit: <><path d="m14.5 5.5 4 4L9 19l-5 1 1-5z" /><path d="m12.5 7.5 4 4" /></>,
  trash: <><path d="M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13M10 11v5M14 11v5" /></>,
  flask: <><path d="M9 3h6M10 3v6l-5 9a2 2 0 0 0 2 3h10a2 2 0 0 0 2-3l-5-9V3" /><path d="M7.5 16h9" /></>,
  close: <path d="m6 6 12 12M18 6 6 18" />,
  menu: <><path d="M4 7h16M4 12h16M4 17h16" /></>,
  chevron: <path d="m9 6 6 6-6 6" />,
};

function Icon({ name, size = 20 }: { name: IconName; size?: number }) {
  return <svg aria-hidden="true" className="icon" fill="none" height={size} viewBox="0 0 24 24" width={size}>{paths[name]}</svg>;
}

const menuGroups = [
  [
    { icon: "search" as IconName, label: "Search", meta: "Find content" },
    { icon: "bookmark" as IconName, label: "Saved queries", meta: "Query list" },
    { icon: "folder" as IconName, label: "File explorer", meta: "Files on device" },
  ],
  [
    { icon: "book" as IconName, label: "Notebook cover defaults", meta: "Library-wide appearance" },
    { icon: "page" as IconName, label: "Page surface defaults", meta: "Library-wide surface" },
  ],
  [
    { icon: "settings" as IconName, label: "Admin", meta: "Workspace controls" },
    { icon: "flask" as IconName, label: "Chronicle test", meta: "Internal screen" },
  ],
];

export default function Home() {
  const navigate = useNavigate();
  const [notebooks, setNotebooks] = useState(initialNotebooks);
  const [menuOpen, setMenuOpen] = useState(true);
  const [sidebarExpanded, setSidebarExpanded] = useState(true);
  const [dark, setDark] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Notebook | null>(null);
  const [renaming, setRenaming] = useState<number | null>(null);
  const [notice, setNotice] = useState("");
  const showNotice = (message: string) => {
    setNotice(message);
    window.setTimeout(() => setNotice(""), 2200);
  };

  const createNotebook = () => {
    const id = Date.now();
    setNotebooks((items) => [{ id, title: "Untitled Notebook", pages: 1, updated: "Just now", color: "ochre", motif: "plain" }, ...items]);
    setRenaming(id);
    navigate("/notebook/new/setup");
  };

  return (
    <main className={dark ? "app dark" : "app"}>
      <header className="topbar">
        <div className="title-lockup">
          <span className="brand-mark"><Icon name="archive" size={22} /></span>
          <div>
            <span className="brand-name">INKWISE</span>
            <h1>Notebooks</h1>
          </div>
        </div>

        <div className="top-actions">
          <button className="search-action" onClick={() => navigate("/search")} type="button">
            <Icon name="search" /><span>Search notes</span>
          </button>
          <button aria-expanded={menuOpen} aria-label={menuOpen ? "Close library sidebar" : "Open library sidebar"} className="icon-button sidebar-toggle" onClick={() => setMenuOpen(!menuOpen)} type="button">
            <Icon name={menuOpen ? "close" : "menu"} size={22} />
          </button>
        </div>
      </header>

      <div className="library-layout">
        {menuOpen && <button aria-label="Close sidebar" className="sidebar-scrim" onClick={() => setMenuOpen(false)} type="button" />}
        <aside className={`library-sidebar ${menuOpen ? "open" : ""} ${sidebarExpanded ? "expanded" : "compact"}`}>
          <div className="sidebar-topline">
            <div className="sidebar-heading">Library</div>
            <button aria-label={sidebarExpanded ? "Collapse sidebar" : "Expand sidebar"} className="sidebar-expand" onClick={() => setSidebarExpanded(!sidebarExpanded)} type="button">
              <Icon name="chevron" size={16} />
            </button>
          </div>
          {menuGroups.map((group, index) => (
            <nav className="sidebar-group" key={index}>
              {group.map((item) => {
                const paths: Record<string, string> = {
                  "Search": "/search", "Saved queries": "/queries", "File explorer": "/files",
                  "Notebook cover defaults": "/settings/cover/default", "Page surface defaults": "/settings/page/default",
                  "Admin": "/admin", "Chronicle test": "/chronicle-test",
                };
                return <button key={item.label} onClick={() => { setMenuOpen(false); navigate(paths[item.label]); }} type="button">
                  <span className="sidebar-icon"><Icon name={item.icon} /></span>
                  <span><strong>{item.label}</strong><small>{item.meta}</small></span>
                </button>;
              })}
            </nav>
          ))}
          <nav className="sidebar-group sidebar-theme">
            <button onClick={() => setDark(!dark)} type="button">
              <span className="sidebar-icon"><Icon name="theme" /></span>
              <span><strong>{dark ? "Use light theme" : "Use dark theme"}</strong><small>Change appearance</small></span>
            </button>
          </nav>
        </aside>

      <section className="library">
        <div className="library-intro">
          <div>
            <p className="eyebrow">YOUR LIBRARY</p>
            <h2>{notebooks.length ? "Continue where you left off" : "A place for every thought"}</h2>
          </div>
          {!!notebooks.length && <span className="notebook-count">{notebooks.length} notebooks</span>}
        </div>

        {notebooks.length ? (
          <div className="notebook-grid">
            {notebooks.map((notebook) => (
              <article className="notebook-card" key={notebook.id}>
                <button className={`notebook-cover ${notebook.color} motif-${notebook.motif}`} onClick={() => navigate(`/notebook/${notebook.id}`)} type="button">
                  <span className="binding" />
                  <span className="cover-rule" />
                  <span className="cover-label">
                    <small>INKWISE · VOL. {String(notebook.id).slice(-2).padStart(2, "0")}</small>
                    {renaming === notebook.id ? (
                      <input
                        aria-label="Notebook title"
                        autoFocus
                        defaultValue={notebook.title}
                        onBlur={(event) => {
                          const title = event.target.value.trim() || notebook.title;
                          setNotebooks((items) => items.map((item) => item.id === notebook.id ? { ...item, title } : item));
                          setRenaming(null);
                        }}
                        onClick={(event) => event.stopPropagation()}
                        onKeyDown={(event) => { if (event.key === "Enter") event.currentTarget.blur(); }}
                      />
                    ) : <strong>{notebook.title}</strong>}
                    <span>{notebook.updated}</span>
                  </span>
                  <span className="cover-corner" />
                </button>
                <div className="card-meta">
                  <span>{notebook.pages} {notebook.pages === 1 ? "page" : "pages"}</span>
                  <div className="card-actions">
                    <button aria-label={`Rename ${notebook.title}`} onClick={() => setRenaming(notebook.id)} title="Rename" type="button"><Icon name="edit" size={18} /></button>
                    <button aria-label={`Related notes for ${notebook.title}`} onClick={() => navigate(`/notebook/${notebook.id}/related`)} title="Related notes" type="button"><Icon name="link" size={18} /></button>
                    <button aria-label={`Delete ${notebook.title}`} className="delete-action" onClick={() => setDeleteTarget(notebook)} title="Delete" type="button"><Icon name="trash" size={18} /></button>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state">
            <div className="empty-emblem"><Icon name="book" size={34} /><span /></div>
            <h2>No notebooks yet</h2>
            <p>Create your first notebook and give your ideas somewhere to live.</p>
            <button onClick={createNotebook} type="button"><Icon name="plus" size={18} />Create notebook</button>
          </div>
        )}
      </section>
      </div>

      <button aria-label="Create notebook" className="fab" onClick={createNotebook} type="button"><Icon name="plus" size={25} /><span>New notebook</span></button>

      {deleteTarget && (
        <div className="dialog-backdrop" role="presentation" onMouseDown={() => setDeleteTarget(null)}>
          <div aria-labelledby="delete-title" aria-modal="true" className="delete-dialog" onMouseDown={(event) => event.stopPropagation()} role="dialog">
            <button aria-label="Close dialog" className="dialog-close" onClick={() => setDeleteTarget(null)} type="button"><Icon name="close" /></button>
            <span className="dialog-icon"><Icon name="trash" size={23} /></span>
            <p className="eyebrow">PERMANENT ACTION</p>
            <h2 id="delete-title">Delete “{deleteTarget.title}”?</h2>
            <p>This permanently removes every page, stroke, OCR result, and search index in this notebook. This cannot be undone.</p>
            <div className="dialog-actions">
              <button onClick={() => setDeleteTarget(null)} type="button">Keep notebook</button>
              <button className="confirm-delete" onClick={() => { setNotebooks((items) => items.filter((item) => item.id !== deleteTarget.id)); setDeleteTarget(null); }} type="button">Delete permanently</button>
            </div>
          </div>
        </div>
      )}

      {notice && <div className="toast" role="status">{notice}</div>}
    </main>
  );
}
