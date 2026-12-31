// These are test expectations, never the source of a response.
export const scenarios = Object.freeze({
  pass:'PASS', fail:'FAILED', missing:'MISSING', stale:'STALE', skip:'INCOMPLETE',
  dirty:'DIRTY_WORKTREE', duplicate:'PASS', conflict:'CONFLICTING_EVIDENCE',
  corrupt:'INTEGRITY_FAILURE'
})
