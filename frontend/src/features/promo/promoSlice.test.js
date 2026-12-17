import { describe, expect, it } from 'vitest';
import reducer, { codeSelected, fetchPromo } from './promoSlice';

const initial = reducer(undefined, { type: 'init' });
const details = (code, remaining) => ({ code, maxRedemptions: 10, remaining });

describe('promoSlice', () => {
  it('ignores an older response that arrives after a newer one', () => {
    let state = reducer(initial, fetchPromo.pending('r1', 'SAVE50'));
    state = reducer(state, fetchPromo.pending('r2', 'SAVE50'));
    state = reducer(state, fetchPromo.fulfilled(details('SAVE50', 3), 'r2', 'SAVE50'));
    state = reducer(state, fetchPromo.fulfilled(details('SAVE50', 9), 'r1', 'SAVE50'));
    expect(state.details.remaining).toBe(3);
  });

  it('ignores a response for a code that is no longer being viewed', () => {
    let state = reducer(initial, fetchPromo.pending('r1', 'SAVE50'));
    state = reducer(state, codeSelected('OTHER'));
    state = reducer(state, fetchPromo.fulfilled(details('SAVE50', 9), 'r1', 'SAVE50'));
    expect(state.details).toBeNull();
  });

  it('keeps the last known count when the service becomes unreachable', () => {
    let state = reducer(initial, fetchPromo.pending('r1', 'SAVE50'));
    state = reducer(state, fetchPromo.fulfilled(details('SAVE50', 4), 'r1', 'SAVE50'));
    state = reducer(state, fetchPromo.pending('r2', 'SAVE50'));
    state = reducer(state, fetchPromo.rejected(null, 'r2', 'SAVE50', { error: 'UNREACHABLE' }));
    expect(state.details.remaining).toBe(4);
    expect(state.error.error).toBe('UNREACHABLE');
  });
});
