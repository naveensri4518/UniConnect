// Answer options for the Screen 2 questions. Values must match the backend enums.

export const SAFETY_OPTIONS = [
  {
    value: 'SAFE',
    title: "I'm safe right now",
    description: 'I can take my time with the next questions.',
  },
  {
    value: 'NEED_IMMEDIATE_HELP',
    title: 'I feel unsafe or need immediate help',
    description: 'Skip the rest and show me where to reach a person.',
  },
];

export const URGENCY_OPTIONS = [
  { value: 'STANDARD_48H', title: 'Standard', pill: '48 hours', description: 'I can wait a couple of days.' },
  { value: 'PRIORITY_NEXT_DAY', title: 'Priority', pill: 'Next day', description: 'I would like support by tomorrow.' },
  { value: 'URGENT_SAME_DAY', title: 'Urgent', pill: 'Same day', description: 'I need support today.' },
];

export const SOURCE_LABELS = {
  GEMINI: 'AI-assisted summary (Google Gemini)',
  MOCK: 'Built-in guidance engine',
  MOCK_FALLBACK: 'Built-in guidance engine',
  SAFETY_BYPASS: 'Safety check',
};

export const DETAILS_MAX_CHARS = 1000;
