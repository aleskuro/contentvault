/** Domain vocabulary shared by the API and the client. */

export const IDEA_STATUSES = [
  'inbox',
  'backlog',
  'researching',
  'developing',
  'ready',
  'in_production',
  'published',
  'archived',
] as const;
export type IdeaStatus = (typeof IDEA_STATUSES)[number];

export const IDEA_STATUS_LABELS: Record<IdeaStatus, string> = {
  inbox: 'Inbox',
  backlog: 'Backlog',
  researching: 'Researching',
  developing: 'Developing',
  ready: 'Ready',
  in_production: 'In Production',
  published: 'Published',
  archived: 'Archived',
};

/** Statuses that still need work. Used for "open" counts and overdue checks. */
export const OPEN_STATUSES = [
  'inbox',
  'backlog',
  'researching',
  'developing',
  'ready',
  'in_production',
] as const satisfies readonly IdeaStatus[];

export const PRIORITIES = ['none', 'low', 'medium', 'high', 'urgent'] as const;
export type Priority = (typeof PRIORITIES)[number];

export const PRIORITY_LABELS: Record<Priority, string> = {
  none: 'No priority',
  low: 'Low',
  medium: 'Medium',
  high: 'High',
  urgent: 'Urgent',
};

export const PLATFORMS = [
  'youtube',
  'instagram',
  'tiktok',
  'linkedin',
  'x',
  'facebook',
  'threads',
  'pinterest',
  'blog',
  'newsletter',
  'podcast',
  'website',
  'other',
] as const;
export type Platform = (typeof PLATFORMS)[number];

export const PLATFORM_LABELS: Record<Platform, string> = {
  youtube: 'YouTube',
  instagram: 'Instagram',
  tiktok: 'TikTok',
  linkedin: 'LinkedIn',
  x: 'X',
  facebook: 'Facebook',
  threads: 'Threads',
  pinterest: 'Pinterest',
  blog: 'Blog',
  newsletter: 'Newsletter',
  podcast: 'Podcast',
  website: 'Website',
  other: 'Other',
};

/** Caption length limits, used for the live counter in the idea workspace. */
export const CAPTION_LIMITS: Partial<Record<Platform, number>> = {
  youtube: 5000,
  instagram: 2200,
  tiktok: 2200,
  linkedin: 3000,
  x: 280,
  threads: 500,
  pinterest: 500,
};

export const CONTENT_FORMATS = [
  'short_video',
  'long_video',
  'carousel',
  'image_post',
  'text_post',
  'thread',
  'story',
  'live_stream',
  'article',
  'newsletter_issue',
  'podcast_episode',
  'webinar',
  'case_study',
  'infographic',
  'other',
] as const;
export type ContentFormat = (typeof CONTENT_FORMATS)[number];

export const CONTENT_FORMAT_LABELS: Record<ContentFormat, string> = {
  short_video: 'Short video',
  long_video: 'Long video',
  carousel: 'Carousel',
  image_post: 'Image post',
  text_post: 'Text post',
  thread: 'Thread',
  story: 'Story',
  live_stream: 'Live stream',
  article: 'Article',
  newsletter_issue: 'Newsletter issue',
  podcast_episode: 'Podcast episode',
  webinar: 'Webinar',
  case_study: 'Case study',
  infographic: 'Infographic',
  other: 'Other',
};

export const OBJECTIVES = [
  'awareness',
  'engagement',
  'education',
  'authority',
  'community',
  'leads',
  'conversion',
  'retention',
] as const;
export type Objective = (typeof OBJECTIVES)[number];

export const OBJECTIVE_LABELS: Record<Objective, string> = {
  awareness: 'Awareness',
  engagement: 'Engagement',
  education: 'Education',
  authority: 'Authority',
  community: 'Community',
  leads: 'Lead generation',
  conversion: 'Conversion',
  retention: 'Retention',
};

export const RESOURCE_TYPES = [
  'script',
  'hook',
  'caption',
  'headline',
  'social_post',
  'image',
  'video',
  'audio',
  'pdf',
  'document',
  'url',
  'screenshot',
  'template',
] as const;
export type ResourceType = (typeof RESOURCE_TYPES)[number];

export const RESOURCE_TYPE_LABELS: Record<ResourceType, string> = {
  script: 'Script',
  hook: 'Hook',
  caption: 'Caption',
  headline: 'Headline',
  social_post: 'Social post',
  image: 'Image',
  video: 'Video',
  audio: 'Audio',
  pdf: 'PDF',
  document: 'Document',
  url: 'URL',
  screenshot: 'Screenshot',
  template: 'Template',
};

export const RESOURCE_TYPE_PLURALS: Record<ResourceType, string> = {
  script: 'Scripts',
  hook: 'Hooks',
  caption: 'Captions',
  headline: 'Headlines',
  social_post: 'Social posts',
  image: 'Images',
  video: 'Videos',
  audio: 'Audio',
  pdf: 'PDFs',
  document: 'Documents',
  url: 'URLs',
  screenshot: 'Screenshots',
  template: 'Templates',
};

/** Resource types whose content is text written in the app. */
export const TEXT_RESOURCE_TYPES = [
  'script',
  'hook',
  'caption',
  'headline',
  'social_post',
  'template',
] as const satisfies readonly ResourceType[];

/** Resource types whose content is an uploaded file. */
export const FILE_RESOURCE_TYPES = [
  'image',
  'video',
  'audio',
  'pdf',
  'document',
  'screenshot',
] as const satisfies readonly ResourceType[];

export function isTextResource(type: ResourceType): boolean {
  return (TEXT_RESOURCE_TYPES as readonly ResourceType[]).includes(type);
}

export function isFileResource(type: ResourceType): boolean {
  return (FILE_RESOURCE_TYPES as readonly ResourceType[]).includes(type);
}

export const RESEARCH_TYPES = [
  'article',
  'website',
  'competitor',
  'social_post',
  'statistic',
  'industry_report',
  'case_study',
  'screenshot',
  'document',
] as const;
export type ResearchType = (typeof RESEARCH_TYPES)[number];

export const RESEARCH_TYPE_LABELS: Record<ResearchType, string> = {
  article: 'Article',
  website: 'Website',
  competitor: 'Competitor content',
  social_post: 'Social media post',
  statistic: 'Statistic',
  industry_report: 'Industry report',
  case_study: 'Case study',
  screenshot: 'Screenshot',
  document: 'Research document',
};

export const CAMPAIGN_STATUSES = ['planned', 'active', 'completed'] as const;
export type CampaignStatus = (typeof CAMPAIGN_STATUSES)[number];

export const CAMPAIGN_STATUS_LABELS: Record<CampaignStatus, string> = {
  planned: 'Planned',
  active: 'Active',
  completed: 'Completed',
};

export const CALENDAR_ENTRY_TYPES = ['crosspost', 'milestone', 'task', 'event'] as const;
export type CalendarEntryType = (typeof CALENDAR_ENTRY_TYPES)[number];

export const CALENDAR_ENTRY_TYPE_LABELS: Record<CalendarEntryType, string> = {
  crosspost: 'Cross-post',
  milestone: 'Milestone',
  task: 'Task',
  event: 'Event',
};

export const DRAFT_FIELDS = ['script', 'outline', 'caption', 'hook'] as const;
export type DraftField = (typeof DRAFT_FIELDS)[number];

export const DRAFT_FIELD_LABELS: Record<DraftField, string> = {
  script: 'Script',
  outline: 'Outline',
  caption: 'Caption',
  hook: 'Hook',
};

export const WORKSPACE_ROLES = ['owner', 'editor', 'viewer'] as const;
export type WorkspaceRole = (typeof WORKSPACE_ROLES)[number];

export const WORKSPACE_ROLE_LABELS: Record<WorkspaceRole, string> = {
  owner: 'Owner',
  editor: 'Editor',
  viewer: 'Viewer',
};

/** Palette for user-defined categories, tags, pillars, collections and campaigns. */
export const LABEL_COLORS = [
  'slate',
  'red',
  'orange',
  'amber',
  'lime',
  'green',
  'teal',
  'sky',
  'blue',
  'violet',
  'pink',
  'brown',
] as const;
export type LabelColor = (typeof LABEL_COLORS)[number];

export const LABEL_ICONS = [
  'folder',
  'lightbulb',
  'book-open',
  'graduation-cap',
  'megaphone',
  'trending-up',
  'target',
  'users',
  'heart',
  'star',
  'camera',
  'video',
  'mic',
  'pen-line',
  'newspaper',
  'code',
  'briefcase',
  'shopping-bag',
  'coffee',
  'globe',
  'leaf',
  'music',
  'palette',
  'rocket',
  'shield',
  'sparkles',
  'trophy',
  'wrench',
  'zap',
  'message-circle',
] as const;
export type LabelIcon = (typeof LABEL_ICONS)[number];

export const IDEA_SORTS = [
  'updated',
  'created',
  'title',
  'priority',
  'status',
  'due',
  'scheduled',
  'number',
] as const;
export type IdeaSort = (typeof IDEA_SORTS)[number];

export const IDEA_SORT_LABELS: Record<IdeaSort, string> = {
  updated: 'Last updated',
  created: 'Date created',
  title: 'Title',
  priority: 'Priority',
  status: 'Status',
  due: 'Due date',
  scheduled: 'Publication date',
  number: 'ID',
};

export const SEARCH_ENTITY_TYPES = [
  'idea',
  'research',
  'resource',
  'collection',
  'campaign',
  'category',
  'pillar',
  'tag',
] as const;
export type SearchEntityType = (typeof SEARCH_ENTITY_TYPES)[number];

export const SEARCH_ENTITY_LABELS: Record<SearchEntityType, string> = {
  idea: 'Ideas',
  research: 'Research',
  resource: 'Resources',
  collection: 'Collections',
  campaign: 'Campaigns',
  category: 'Categories',
  pillar: 'Pillars',
  tag: 'Tags',
};

export const IDEA_KEY_PREFIX = 'CV';

/** Human-readable identifier, for example "CV-42". */
export function ideaKey(number: number): string {
  return `${IDEA_KEY_PREFIX}-${number}`;
}

export const MAX_PAGE_SIZE = 100;
export const DEFAULT_PAGE_SIZE = 25;
export const MAX_BULK_IDS = 1000;
