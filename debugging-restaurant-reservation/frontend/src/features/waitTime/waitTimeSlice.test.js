import assert from 'node:assert/strict';
import { test } from 'node:test';
import { configureStore } from '@reduxjs/toolkit';
import reducer, { fetchWaitTime } from './waitTimeSlice.js';

const wait = (waitlistId, estimatedMinutes) => ({ waitlistId, estimatedMinutes });

test('a late response for the previous party is ignored', () => {
  let state = reducer(undefined, fetchWaitTime.pending('r1', 1));
  state = reducer(state, fetchWaitTime.pending('r2', 2));
  state = reducer(state, fetchWaitTime.fulfilled(wait(2, 17), 'r2', 2));
  state = reducer(state, fetchWaitTime.fulfilled(wait(1, 53), 'r1', 1));
  assert.equal(state.waitlistId, 2);
  assert.equal(state.estimatedMinutes, 17);
});

test('an old response is ignored after switching away and back', () => {
  let state = reducer(undefined, fetchWaitTime.pending('r1', 1));
  state = reducer(state, fetchWaitTime.pending('r2', 2));
  state = reducer(state, fetchWaitTime.pending('r3', 1));
  state = reducer(state, fetchWaitTime.fulfilled(wait(1, 5), 'r3', 1));
  state = reducer(state, fetchWaitTime.fulfilled(wait(1, 53), 'r1', 1));
  assert.equal(state.estimatedMinutes, 5);
});

test('switching party clears the previous estimate', () => {
  let state = reducer(undefined, fetchWaitTime.pending('r1', 1));
  state = reducer(state, fetchWaitTime.fulfilled(wait(1, 53), 'r1', 1));
  state = reducer(state, fetchWaitTime.pending('r2', 2));
  assert.equal(state.estimatedMinutes, null);
});

test('a slow response is not overtaken by polls for the same party', async () => {
  let calls = 0;
  globalThis.fetch = async () => {
    calls += 1;
    await new Promise((resolve) => setTimeout(resolve, 50));
    return { ok: true, json: async () => wait(1, 29) };
  };
  const store = configureStore({ reducer: { waitTime: reducer } });
  await Promise.all([store.dispatch(fetchWaitTime(1)), store.dispatch(fetchWaitTime(1))]);
  assert.equal(calls, 1);
  assert.equal(store.getState().waitTime.estimatedMinutes, 29);
});
