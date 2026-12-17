import assert from 'node:assert/strict';
import { test } from 'node:test';
import reducer, { fetchWaitlist } from './waitlistSlice.js';

test('a loaded waitlist ends up in the store', () => {
  const parties = [{ id: 1, partyName: 'Sharma' }];
  const state = reducer(undefined, fetchWaitlist.fulfilled(parties, 'r1'));
  assert.deepEqual(state.list, parties);
  assert.equal(state.status, 'succeeded');
});
