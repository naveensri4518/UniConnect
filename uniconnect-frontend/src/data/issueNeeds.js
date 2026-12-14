// The 8 check-in cards. The id must match IssueNeed.code in the backend enum.
export const ISSUE_NEEDS = [
  { id: 'money-fee-stress', title: 'Money/fee stress', description: 'Tuition, fees, or money for daily needs.', tone: 'lavender' },
  { id: 'falling-behind', title: 'Falling behind in classes', description: 'Missed lectures or hard course material.', tone: 'sage' },
  { id: 'overwhelmed', title: 'Feeling overwhelmed', description: 'Too much at once and hard to keep up.', tone: 'rose' },
  { id: 'exam-deadline', title: 'Worried about an exam or deadline', description: 'Upcoming test, submission, or due date.', tone: 'sand' },
  { id: 'housing', title: "Problems with where I'm staying", description: 'Hostel, housing, or living conditions.', tone: 'lavender' },
  { id: 'mess-food', title: 'Mess food quality or hygiene', description: 'Concerns about meals or food safety.', tone: 'sage' },
  { id: 'class-access', title: 'Need help accessing classes', description: 'Physical, digital, or accessibility barriers.', tone: 'rose' },
  { id: 'unsure', title: 'Not sure where to start', description: 'Describe the feeling and we will help you sort it out.', tone: 'sand' },
];

export const ISSUE_LABELS = Object.fromEntries(ISSUE_NEEDS.map((need) => [need.id, need.title]));
