import { useState, type ReactNode } from "react";
import { useNavigate, useParams } from "react-router";

type Glyph =
  | "back" | "more" | "pen" | "eraser" | "minus" | "plus" | "fit" | "ink" | "text"
  | "refresh" | "delete" | "edit" | "search" | "folder" | "file" | "markdown"
  | "handwritten" | "chevron" | "close" | "link" | "bookmark";

const glyphs: Record<Glyph, ReactNode> = {
  back: <path d="m15 18-6-6 6-6" />,
  more: <><circle cx="5" cy="12" r="1.2" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="1.2" fill="currentColor" stroke="none"/><circle cx="19" cy="12" r="1.2" fill="currentColor" stroke="none"/></>,
  pen: <><path d="m15 5 4 4L8 20l-5 1 1-5z"/><path d="m13 7 4 4"/></>,
  eraser: <><path d="m8 18-4-4L14 4l5 5-9 9z"/><path d="m11 7 5 5M8 18h11"/></>,
  minus: <path d="M5 12h14"/>, plus: <path d="M12 5v14M5 12h14"/>,
  fit: <><path d="M8 4H4v4M16 4h4v4M20 16v4h-4M4 16v4h4"/><path d="M9 9h6v6H9z"/></>,
  ink: <path d="M6 17c3-6 5-10 7-12 1.5 3 3 6 5 9-2 0-3.5.3-4.5 1-2 1.5-3.8 2.2-7.5 2Z"/>,
  text: <><path d="M5 6h14M12 6v13M8 19h8"/></>,
  refresh: <><path d="M19 7v5h-5"/><path d="M18 12a7 7 0 1 0-1 5"/></>,
  delete: <><path d="M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13M10 11v5M14 11v5"/></>,
  edit: <><path d="m14 5 5 5-10 9-5 1 1-5z"/><path d="m12 7 5 5"/></>,
  search: <><circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 4.5 4.5"/></>,
  folder: <path d="M3.5 7.5h6l2-2h9v13h-17z"/>,
  file: <><path d="M6 3.5h9l3 3v14H6z"/><path d="M15 3.5v3h3"/></>,
  markdown: <><path d="M4 17V7l4 5 4-5v10M15 12h5M17.5 9.5V17M15.5 15l2 2 2-2"/></>,
  handwritten: <><path d="m4 18 3-1 10-10-3-3L4 14z"/><path d="M11 19h9"/></>,
  chevron: <path d="m9 6 6 6-6 6"/>, close: <path d="m6 6 12 12M18 6 6 18"/>,
  link: <><path d="m10 14-2 2a3 3 0 0 1-4-4l3-3a3 3 0 0 1 4 0"/><path d="m14 10 2-2a3 3 0 0 1 4 4l-3 3a3 3 0 0 1-4 0M9 12h6"/></>,
  bookmark: <path d="M6 4h12v16l-6-4-6 4z"/>,
};

function Icon({ name, size = 20 }: { name: Glyph; size?: number }) {
  return <svg aria-hidden="true" className="icon" fill="none" height={size} viewBox="0 0 24 24" width={size}>{glyphs[name]}</svg>;
}

function ScreenBar({ title, action, children }: { title: string; action?: ReactNode; children?: ReactNode }) {
  const navigate = useNavigate();
  return <header className="screen-bar">
    <button aria-label="Back" className="bar-button" onClick={() => navigate(-1)} type="button"><Icon name="back"/></button>
    <div className="screen-title"><small>INKWISE</small><h1>{title}</h1></div>
    <div className="bar-actions">{children}{action}</div>
  </header>;
}

function Overflow({ notebook = false }: { notebook?: boolean }) {
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);
  return <div className="screen-overflow">
    <button aria-expanded={open} aria-label="More options" className="bar-button" onClick={() => setOpen(!open)} type="button"><Icon name="more"/></button>
    {open && <div className="mini-menu">
      {notebook && <button onClick={() => navigate("related")} type="button">Related notebooks</button>}
      {notebook && <button onClick={() => navigate("/settings/cover/notebook")} type="button">Notebook cover</button>}
      <button onClick={() => navigate("/settings/page/notebook")} type="button">Notebook page style</button>
      <button onClick={() => navigate("/settings/page/page")} type="button">This page style</button>
      {notebook && <button className="danger-text" type="button">Delete this page</button>}
      {notebook && <button className="danger-text" type="button">Delete notebook</button>}
      {!notebook && <button className="danger-text" type="button">Delete page</button>}
    </div>}
  </div>;
}

function ToolDock({ mode, setMode, single = false, page, setPage, total = 8 }: { mode: "ink" | "text"; setMode: (v: "ink" | "text") => void; single?: boolean; page?: number; setPage?: (page: number) => void; total?: number }) {
  const [penOpen, setPenOpen] = useState(false);
  return <div className="tool-dock">
    <div className="mode-switch">
      <button className={mode === "ink" ? "active" : ""} onClick={() => setMode("ink")} type="button"><Icon name="ink" size={17}/>Ink</button>
      <button className={mode === "text" ? "active" : ""} onClick={() => setMode("text")} type="button"><Icon name="text" size={17}/>Text</button>
    </div>
    <span className="dock-divider"/>
    {page !== undefined && setPage && <>
      <div className="pager-controls">
        <button aria-label="Previous page" disabled={page === 1} onClick={() => setPage(Math.max(1, page - 1))} type="button"><Icon name="back" size={17}/></button>
        <span>{page} / {total}</span>
        <button aria-label="Next page" disabled={page === total} onClick={() => setPage(Math.min(total, page + 1))} type="button"><Icon name="chevron" size={17}/></button>
      </div>
      <span className="dock-divider"/>
    </>}
    {mode === "ink" ? <>
      <div className="pen-wrap">
        <button className="dock-tool selected" onClick={() => setPenOpen(!penOpen)} type="button"><Icon name="pen"/><span>Pen</span></button>
        {penOpen && <div className="pen-popover"><label>WIDTH <input max="12" min="1" type="range"/></label><div className="swatches"><button className="black"/><button className="blue"/><button className="rust"/><button className="gold"/></div></div>}
      </div>
      <button className="dock-tool" type="button"><Icon name="eraser"/><span>Eraser</span></button>
      <span className="dock-divider"/>
      <button aria-label="Zoom out" className="dock-tool compact" type="button"><Icon name="minus"/></button>
      <span className="zoom-value">100%</span>
      <button aria-label="Zoom in" className="dock-tool compact" type="button"><Icon name="plus"/></button>
      <button className="dock-tool compact fit" type="button"><Icon name="fit"/><span>Fit</span></button>
    </> : <>
      <button className="dock-tool" type="button"><Icon name="refresh"/><span>Refresh OCR</span></button>
      <button className="dock-tool ocr-primary" type="button"><Icon name="text"/><span>{single ? "Run OCR" : "Run page OCR"}</span></button>
    </>}
  </div>;
}

const writtenLines = [
  "Quarterly product review", "Focus on the smallest complete loop.", "Confirm the beta timeline with design",
  "and engineering before interviews.", "• prototype the archive flow", "• test search language with 5 people",
];

function PaperPage({ compact = false }: { compact?: boolean }) {
  return <article className={`paper-page ${compact ? "compact" : ""}`}>
    <div className="paper-date">OCTOBER 18 · FIELD NOTES</div>
    <h2>Project roadmap</h2>
    <div className="handwriting">{writtenLines.map((line, i) => <p className={i === 2 ? "highlight-line" : ""} key={line}>{line}</p>)}</div>
    <div className="paper-note"><strong># next</strong><span>Keep decisions visible, useful, and easy to revisit.</span></div>
    <span className="page-number">12</span>
  </article>;
}

export function NotebookScreen() {
  const [mode, setMode] = useState<"ink" | "text">("ink");
  const [page, setPage] = useState(2);
  const total = 8;
  const navigate = useNavigate();
  return <main className="workspace-screen">
  <ScreenBar title="Field Notes"><button aria-label="Delete page" className="bar-button danger-text" type="button">Del</button><button aria-label="Rename notebook" className="bar-button quiet" type="button"><Icon name="edit" size={18}/></button><Overflow notebook/></ScreenBar>
    <section className="pager-workspace">
      {mode === "ink" ? <div className="page-rail">
        <PaperPage/>
        <button className="page-peek add-page" onClick={() => navigate("setup")} type="button"><span><Icon name="plus"/>Add page</span></button>
      </div> : <TextPage/>}
      <ToolDock mode={mode} setMode={setMode}/>
      <footer className="pager-bar">
        <small>Swipe for pages</small>
        <div className="pager-controls" style={{ justifySelf: "end" }}>
          <button aria-label="Previous page" disabled={page === 1} onClick={() => setPage(Math.max(1, page - 1))} type="button"><Icon name="back" size={17}/></button>
          <span>{page} / {total}</span>
          <button aria-label="Next page" disabled={page === total} onClick={() => setPage(Math.min(total, page + 1))} type="button"><Icon name="chevron" size={17}/></button>
        </div>
      </footer>
    </section>
  </main>;
}

function TextPage() {
  return <article className="ocr-page"><div><p className="eyebrow">OCR TRANSCRIPTION</p><h2>Project roadmap</h2><p>Quarterly product review</p><p>Focus on the smallest complete loop. Confirm the <mark>beta timeline</mark> with design and engineering before interviews.</p><ul><li>Prototype the archive flow</li><li>Test search language with five people</li></ul></div><aside><p className="eyebrow">KEY TERMS</p><span>beta timeline</span><span>archive flow</span><span>interviews</span></aside></article>;
}

export function HandwrittenScreen() {
  const [mode, setMode] = useState<"ink" | "text">("ink");
  return <main className="workspace-screen"><ScreenBar title="Project roadmap"><Overflow/></ScreenBar><section className="single-page-workspace">{mode === "ink" ? <PaperPage/> : <TextPage/>}<ToolDock mode={mode} setMode={setMode} single/></section></main>;
}

const markdown = `# Research synthesis\n\nA useful archive should feel **quiet**, but never passive.\n\n## Priorities\n\n- Make retrieval feel immediate\n- Preserve the texture of handwriting\n- Keep advanced tools out of the way\n\n> The notebook is the interface.`;
export function MarkdownScreen() {
  const [preview, setPreview] = useState(false); const [text, setText] = useState(markdown);
  return <main className="subscreen"><ScreenBar title="Note"><div className="segmented"><button className={!preview ? "active" : ""} onClick={() => setPreview(false)} type="button">Raw</button><button className={preview ? "active" : ""} onClick={() => setPreview(true)} type="button">Preview</button></div></ScreenBar><section className="markdown-stage">{preview ? <article className="markdown-preview"><h1>Research synthesis</h1><p>A useful archive should feel <strong>quiet</strong>, but never passive.</p><h2>Priorities</h2><ul><li>Make retrieval feel immediate</li><li>Preserve the texture of handwriting</li><li>Keep advanced tools out of the way</li></ul><blockquote>The notebook is the interface.</blockquote></article> : <textarea aria-label="Markdown content" onChange={e => setText(e.target.value)} value={text}/>}<span className="save-state">Saved on device</span></section></main>;
}

export function NewPageScreen() {
  const navigate = useNavigate(); const [name, setName] = useState("Field Notes");
  return <main className="subscreen setup-screen"><ScreenBar title="New page"/><section className="setup-card"><p className="eyebrow">ADD TO NOTEBOOK</p><label className="notebook-name-label">Notebook name<input onChange={e => setName(e.target.value)} value={name}/></label><p className="helper">You can rename the notebook above.</p><div className="note-type-grid"><button onClick={() => navigate("/note/markdown/new")} type="button"><span><Icon name="markdown" size={30}/></span><strong>Markdown note</strong><small>Structured writing with a clean preview.</small></button><button onClick={() => navigate("/notebook/1/page/new")} type="button"><span><Icon name="handwritten" size={30}/></span><strong>Handwritten note</strong><small>A fresh paper page for ink and OCR.</small></button></div></section></main>;
}

const results = [
  { title: "Field Notes", meta: "24 pages", term: "Notebook" },
  { title: "Project roadmap", meta: "Field Notes · 3 matched terms", term: "Note" },
  { title: "Interview themes", meta: "Product Thinking · 2 matched terms", term: "Note" },
];
export function SearchScreen() {
  const [query, setQuery] = useState("");
  const state = query.length === 0 ? "idle" : query.length < 3 ? "short" : query.toLowerCase().includes("xyz") ? "empty" : "results";
  return <main className="subscreen"><ScreenBar title="Search"/><section className="content-column search-content"><label className="hero-search"><Icon name="search" size={24}/><input autoFocus onChange={e => setQuery(e.target.value)} placeholder="Search at least 3 characters…" value={query}/>{query && <button aria-label="Clear" onClick={() => setQuery("")} type="button"><Icon name="close" size={18}/></button>}</label>{state === "idle" && <StateHint icon="search" title="Find anything you’ve written" copy="Search notebook titles, OCR text, and markdown notes."/>}{state === "short" && <StateHint title="Keep typing" copy="Enter at least 3 characters to search."/>}{state === "empty" && <StateHint title="No matches" copy={`Nothing matched “${query}”. Try another phrase.`}/>} {state === "results" && <><ResultSection title="Notebooks" items={results.slice(0,1)}/><ResultSection title="Notes" items={results.slice(1)}/></>}</section></main>;
}

function StateHint({ icon, title, copy }: { icon?: Glyph; title: string; copy: string }) { return <div className="state-hint">{icon && <span><Icon name={icon} size={29}/></span>}<h2>{title}</h2><p>{copy}</p></div>; }
function ResultSection({ title, items }: { title: string; items: typeof results }) { const navigate = useNavigate(); return <section className="result-section"><p className="eyebrow">{title}</p>{items.map(item => <button className="result-card" key={item.title} onClick={() => navigate("/notebook/1")} type="button"><span><strong>{item.title}</strong><small>{item.meta}</small></span><span className="type-tag">{item.term}</span><Icon name="chevron" size={18}/></button>)}</section>; }

export function QueriesScreen() {
  const navigate = useNavigate(); const queries = ["Roadmap signals", "Research follow-ups", "Archive references"];
  return <main className="subscreen"><ScreenBar action={<button className="primary-small" onClick={() => navigate("/queries/new")} type="button"><Icon name="plus" size={17}/>Add</button>} title="Saved queries"/><section className="content-column"><div className="list-heading"><p className="eyebrow">STANDING SEARCHES</p><span>{queries.length} queries</span></div>{queries.map((q, i) => <button className="query-card" onClick={() => navigate(`/queries/${i}`)} key={q} type="button"><span className="query-icon"><Icon name="bookmark"/></span><span><strong>{q}</strong><small>{i + 2} keywords · Updated today</small></span><Icon name="chevron"/></button>)}</section></main>;
}

function ChipInput({ label, color = "" }: { label: string; color?: string }) {
  const [chips, setChips] = useState(label.includes("ignore") ? ["draft", "archived"] : ["timeline", "research", "beta"]); const [value, setValue] = useState("");
  const add = () => { if (value.trim()) { setChips([...chips, value.trim()]); setValue(""); } };
  return <section className="chip-section"><label>{label}</label><div className="add-row"><input onChange={e => setValue(e.target.value)} onKeyDown={e => { if(e.key === "Enter") add(); }} placeholder="Type a word or phrase" value={value}/><button onClick={add} type="button">Add</button></div><div className={`chips ${color}`}>{chips.map(chip => <button onClick={() => setChips(chips.filter(c => c !== chip))} key={chip} type="button">{chip}<Icon name="close" size={13}/></button>)}</div></section>;
}
export function NewQueryScreen() {
  const navigate = useNavigate();
  return <main className="subscreen"><ScreenBar title="New query"/><section className="form-card"><label className="field-label">Query name<input defaultValue="Product planning"/></label><ChipInput label="Words to find"/><ChipInput color="ignore" label="Words to ignore"/><button className="primary-wide" onClick={() => navigate("/queries")} type="button">Save query</button></section></main>;
}
export function QueryResultsScreen() { const { id } = useParams(); return <main className="subscreen"><ScreenBar title={`Results: ${id === "0" ? "Roadmap signals" : "Saved query"}`}/><section className="content-column"><div className="list-heading"><p className="eyebrow">MATCHING NOTES</p><span>3 hits</span></div>{results.slice(1).map((item, i) => <button className="hit-card" key={item.title} type="button"><div><strong>{item.title}</strong><small>{item.meta}</small></div><p>“Confirm the <mark>beta timeline</mark> and gather research notes before…”</p><span className="score">{92 - i * 11}% match</span></button>)}</section></main>; }
export function RelatedScreen() { const navigate = useNavigate(); return <main className="subscreen"><ScreenBar title="Related notebooks"/><section className="content-column"><p className="eyebrow">RELATED TO FIELD NOTES</p>{["Product Thinking","Loose Ideas","Reading Journal"].map((name, i) => <button className="related-card" onClick={() => navigate(`/notebook/${i+2}`)} key={name} type="button"><span className={`mini-cover cover-${i}`}/><span><strong>{name}</strong><small>{82-i*9}% relevance · shared themes in research and planning</small></span><Icon name="chevron"/></button>)}</section></main>; }

export function FileExplorerScreen() {
  const [path, setPath] = useState("/Chronicle"); const [loading, setLoading] = useState(false);
  const refresh = () => { setLoading(true); setTimeout(() => setLoading(false), 600); };
  return <main className="subscreen"><ScreenBar action={<button className="secondary-small" onClick={refresh} type="button"><Icon name="refresh" size={17}/>Refresh</button>} title="File explorer"/><section className="content-column"><div className="path-bar"><span>ON DEVICE</span><code>{path}</code></div>{loading ? <StateHint title="Loading files…" copy="Checking local Chronicle storage."/> : ["notebooks","attachments","index.json","chronicle.db"].map((name, i) => <button className="file-row" key={name} onClick={() => i < 2 && setPath(`${path}/${name}`)} type="button"><span className="file-icon"><Icon name={i < 2 ? "folder" : "file"}/></span><span><strong>{name}</strong><small>{i < 2 ? "Folder" : i === 2 ? "14 KB" : "2.8 MB"}</small></span>{i < 2 && <Icon name="chevron" size={18}/>}</button>)}</section></main>;
}

const coverColors = ["#ad741d","#333f3e","#9b4e39","#667660","#665164","#d0b981"];
export function CoverSettingsScreen() {
  const { scope } = useParams(); const [color, setColor] = useState(coverColors[0]); const title = scope === "default" ? "Default notebook cover" : "Notebook cover";
  return <main className="subscreen"><ScreenBar action={<button className="primary-small" type="button">Save</button>} title={title}/><section className="settings-layout"><div className="settings-preview"><div className="preview-cover" style={{backgroundColor: color}}><span/><div><small>INKWISE · VOL. 01</small><strong>Field Notes</strong><em>ARCHIVE</em></div></div><small>LIVE PREVIEW</small></div><div className="settings-controls"><Picker title="Cover color">{coverColors.map(c => <button aria-label={`Use ${c}`} className={color === c ? "selected" : ""} key={c} onClick={() => setColor(c)} style={{backgroundColor: c}} type="button"/>)}</Picker><Picker title="Ribbon"><button className="ribbon-swatch selected"/><button className="ribbon-swatch green"/><button className="ribbon-swatch red"/><button className="none-swatch">None</button></Picker><SelectRow label="Emblem" value="Archive mark"/><SelectRow label="Title font" value="Newsreader"/><SelectRow label="Title alignment" value="Left"/><SelectRow label="Clip" value="Brass"/></div></section></main>;
}
function Picker({ title, children }: { title: string; children: ReactNode }) { return <section className="picker"><label>{title}</label><div className="picker-row">{children}</div></section>; }
function SelectRow({ label, value }: { label: string; value: string }) { return <button className="select-row" type="button"><span>{label}</span><strong>{value}</strong><Icon name="chevron" size={17}/></button>; }

export function PageSettingsScreen() {
  const { scope } = useParams(); const titles: Record<string,string> = { default: "Default page surface", notebook: "Notebook page style", page: "This page style" }; const [pattern, setPattern] = useState("Dot grid");
  return <main className="subscreen"><ScreenBar action={<button className="primary-small" type="button">Save</button>} title={titles[scope || "page"]}/><section className="settings-layout page-settings"><div className="surface-preview"><div className={`surface-paper pattern-${pattern.toLowerCase().replace(" ","-")}`}><h3>Paper remembers.</h3><p>Ideas become useful when they have somewhere quiet to land.</p></div><small>LIVE PREVIEW</small></div><div className="settings-controls"><Picker title="Pattern">{["Plain","Ruled","Dot grid","Graph"].map(v => <button className={`pattern-choice ${pattern === v ? "selected" : ""}`} onClick={() => setPattern(v)} key={v} type="button">{v}</button>)}</Picker><SelectRow label="Texture" value="Warm fibre"/><Picker title="Paper color">{["#f4efe4","#f7f4eb","#e7e0cf","#dce3db"].map(c => <button className="paper-swatch" key={c} style={{backgroundColor:c}} type="button"/>)}</Picker><button className="import-button" type="button">Import custom texture</button>{scope !== "default" && <button className="reset-button" type="button">Reset to inherited style</button>}</div></section></main>;
}

export function AdminScreen() { return <main className="subscreen utility-screen"><ScreenBar title="Admin"/><StateHint title="Configuration, soon" copy="Administrative tools and workspace configuration will live here."/></main>; }
export function ChronicleTestScreen() { const navigate = useNavigate(); return <main className="subscreen utility-screen"><ScreenBar title="Chronicle test"/><section className="dev-card"><p className="eyebrow">INTERNAL UTILITY</p><h2>Storage test actions</h2><p>Use these controls to create fixture records and inspect local files.</p><button type="button"><Icon name="plus"/>Add test notebook</button><button type="button"><Icon name="plus"/>Add test note</button><button onClick={() => navigate("/files")} type="button"><Icon name="folder"/>Open file explorer</button></section></main>; }
