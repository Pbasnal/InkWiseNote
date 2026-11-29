import { createBrowserRouter } from "react-router";
import Home from "./Home";
import {
  AdminScreen,
  ChronicleTestScreen,
  CoverSettingsScreen,
  FileExplorerScreen,
  HandwrittenScreen,
  MarkdownScreen,
  NewPageScreen,
  NewQueryScreen,
  NotebookScreen,
  PageSettingsScreen,
  QueriesScreen,
  QueryResultsScreen,
  RelatedScreen,
  SearchScreen,
} from "./screens";

export const router = createBrowserRouter([
  { path: "/", Component: Home },
  { path: "/notebook/:id", Component: NotebookScreen },
  { path: "/notebook/:id/page/:pageId", Component: HandwrittenScreen },
  { path: "/note/markdown/:id", Component: MarkdownScreen },
  { path: "/notebook/:id/setup", Component: NewPageScreen },
  { path: "/search", Component: SearchScreen },
  { path: "/queries", Component: QueriesScreen },
  { path: "/queries/new", Component: NewQueryScreen },
  { path: "/queries/:id", Component: QueryResultsScreen },
  { path: "/notebook/:id/related", Component: RelatedScreen },
  { path: "/files", Component: FileExplorerScreen },
  { path: "/settings/cover/:scope", Component: CoverSettingsScreen },
  { path: "/settings/page/:scope", Component: PageSettingsScreen },
  { path: "/admin", Component: AdminScreen },
  { path: "/chronicle-test", Component: ChronicleTestScreen },
  { path: "*", Component: Home },
]);
