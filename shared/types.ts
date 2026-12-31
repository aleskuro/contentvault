/** Response shapes returned by the API and consumed by the client. */
import type {
  CalendarEntryType,
  CampaignStatus,
  ContentFormat,
  DraftField,
  IdeaStatus,
  LabelColor,
  LabelIcon,
  Objective,
  Platform,
  Priority,
  ResearchType,
  ResourceType,
  SearchEntityType,
  WorkspaceRole,
} from './constants';
import type { SavedViewScope } from './schemas/planning';
import type { TemplateFields } from './schemas/ideas';

export interface User {
  id: string;
  name: string;
  email: string;
}

export interface WorkspaceMembership {
  id: string;
  name: string;
  role: WorkspaceRole;
}

export interface Session {
  user: User;
  workspaces: WorkspaceMembership[];
}

export interface Member {
  userId: string;
  name: string;
  email: string;
  role: WorkspaceRole;
  joinedAt: string;
}

export interface LabelRef {
  id: string;
  name: string;
  color: LabelColor;
}

export interface CategoryRef extends LabelRef {
  icon: LabelIcon;
}

export interface TopicRef {
  id: string;
  name: string;
  parentId: string | null;
  parentName: string | null;
}

export interface Category extends CategoryRef {
  description: string | null;
  ideaCount: number;
}

export interface Tag extends LabelRef {
  ideaCount: number;
  resourceCount: number;
  researchCount: number;
}

export interface Pillar extends LabelRef {
  description: string | null;
  ideaCount: number;
}

export interface Topic extends TopicRef {
  ideaCount: number;
}

export interface Collection extends LabelRef {
  icon: LabelIcon;
  description: string | null;
  ideaCount: number;
  resourceCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface Campaign extends LabelRef {
  description: string | null;
  goal: string | null;
  status: CampaignStatus;
  startDate: string | null;
  endDate: string | null;
  ideaCount: number;
  publishedCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface CollectionDetail extends Collection {
  ideas: IdeaSummary[];
  resources: Resource[];
}

export interface CampaignDetail extends Campaign {
  ideas: IdeaSummary[];
}

/** Everything pickers and filters need, loaded once per workspace. */
export interface Taxonomy {
  categories: Category[];
  tags: Tag[];
  pillars: Pillar[];
  topics: Topic[];
  collections: Collection[];
  campaigns: Campaign[];
}

export interface IdeaRef {
  id: string;
  key: string;
  title: string;
  status: IdeaStatus;
  priority: Priority;
  platform: Platform | null;
}

export interface IdeaSummary extends IdeaRef {
  number: number;
  description: string | null;
  format: ContentFormat | null;
  objective: Objective | null;
  category: CategoryRef | null;
  tags: LabelRef[];
  pillars: LabelRef[];
  campaigns: LabelRef[];
  dueDate: string | null;
  scheduledDate: string | null;
  scheduledTime: string | null;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
  researchCount: number;
  resourceCount: number;
}

export interface ResearchRef {
  id: string;
  title: string;
  type: ResearchType;
  source: string | null;
  url: string | null;
  keyFindings: string[];
  archived: boolean;
}

export interface IdeaDetail extends IdeaSummary {
  targetAudience: string | null;
  coreMessage: string | null;
  audienceProblem: string | null;
  angle: string | null;
  hook: string | null;
  alternativeHooks: string[];
  talkingPoints: string[];
  outline: string | null;
  script: string | null;
  caption: string | null;
  callToAction: string | null;
  notes: string | null;
  topics: TopicRef[];
  collections: CategoryRef[];
  relatedIdeas: IdeaRef[];
  research: ResearchRef[];
  resources: Resource[];
  createdByName: string | null;
  deletedAt: string | null;
}

export interface Page<T> {
  items: T[];
  total: number;
  page: number;
  pageSize: number;
}

export interface BoardColumn {
  status: IdeaStatus;
  total: number;
  items: IdeaSummary[];
}

export interface Attachment {
  id: string;
  fileName: string;
  mimeType: string;
  sizeBytes: number;
  createdAt: string;
}

export interface Resource {
  id: string;
  type: ResourceType;
  title: string;
  description: string | null;
  body: string | null;
  url: string | null;
  file: Attachment | null;
  tags: LabelRef[];
  ideas: IdeaRef[];
  collections: CategoryRef[];
  archivedAt: string | null;
  deletedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ResearchRecord {
  id: string;
  type: ResearchType;
  title: string;
  url: string | null;
  source: string | null;
  publishedOn: string | null;
  description: string | null;
  notes: string | null;
  keyFindings: string[];
  tags: LabelRef[];
  attachments: Attachment[];
  ideas: IdeaRef[];
  archivedAt: string | null;
  deletedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface TypeCount<T extends string> {
  type: T;
  count: number;
}

export interface LibraryPage<T, K extends string> extends Page<T> {
  /** Counts per type for the current search, ignoring the type filter. */
  typeCounts: TypeCount<K>[];
}

export interface ContentDraft {
  id: string;
  ideaId: string;
  field: DraftField;
  label: string | null;
  body: string;
  createdAt: string;
  createdByName: string | null;
}

export interface ActivityChange {
  field: string;
  from?: string | null;
  to?: string | null;
  added?: string[];
  removed?: string[];
}

export interface ActivityEntry {
  id: string;
  entityType: string;
  entityId: string;
  entityLabel: string;
  action: string;
  changes: ActivityChange[];
  actorName: string | null;
  createdAt: string;
}

export interface CalendarEntry {
  id: string;
  title: string;
  type: CalendarEntryType;
  date: string;
  time: string | null;
  platform: Platform | null;
  notes: string | null;
  completed: boolean;
  idea: IdeaRef | null;
}

export interface CalendarData {
  /** Ideas whose publication date falls in the range. */
  scheduled: IdeaSummary[];
  /** Ideas whose due date falls in the range. Empty unless requested. */
  due: IdeaSummary[];
  entries: CalendarEntry[];
}

export interface SavedView {
  id: string;
  name: string;
  scope: SavedViewScope;
  query: string;
  createdAt: string;
}

export interface IdeaTemplate {
  id: string;
  name: string;
  description: string | null;
  fields: TemplateFields;
  createdAt: string;
  updatedAt: string;
}

export interface SimilarIdea extends IdeaRef {
  /** 0 to 1, where 1 is the same title. */
  score: number;
}

export interface SearchHit {
  type: SearchEntityType;
  id: string;
  title: string;
  /** Present for ideas. */
  key: string | null;
  status: IdeaStatus | null;
  /** The record's own type for resources and research. */
  subtype: string | null;
  color: LabelColor | null;
  archived: boolean;
  /** Which field matched, when it was not the title. */
  matchedField: string | null;
  snippet: string | null;
  updatedAt: string;
}

export interface SearchResults {
  hits: SearchHit[];
  total: number;
  counts: { type: SearchEntityType; count: number }[];
}

export interface DistributionItem {
  id: string | null;
  label: string;
  color: LabelColor | null;
  count: number;
}

export interface DashboardData {
  totals: {
    total: number;
    newThisWeek: number;
    inDevelopment: number;
    ready: number;
    inProduction: number;
    published: number;
    highPriority: number;
    archived: number;
    overdue: number;
  };
  byStatus: { status: IdeaStatus; count: number }[];
  byPlatform: DistributionItem[];
  byCategory: DistributionItem[];
  byPillar: DistributionItem[];
  recentlyUpdated: IdeaSummary[];
  highPriority: IdeaSummary[];
  upcoming: IdeaSummary[];
  recentActivity: ActivityEntry[];
}

export interface NavCounts {
  inbox: number;
  ideas: number;
  archive: number;
  trash: number;
}

export interface TrashEntry {
  type: 'idea' | 'resource' | 'research';
  id: string;
  title: string;
  /** Idea key, or the record's own type. */
  detail: string;
  at: string;
}

export interface ApiErrorBody {
  error: {
    code: string;
    message: string;
    /** Validation messages keyed by field path. */
    fields?: Record<string, string>;
  };
}
