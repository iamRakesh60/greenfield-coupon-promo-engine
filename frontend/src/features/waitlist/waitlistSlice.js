import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';

export const fetchWaitlist = createAsyncThunk(
  'waitlist/fetchWaitlist',
  async () => {
    const response = await fetch('/api/waitlist');
    if (!response.ok) {
      throw new Error('Failed to fetch waitlist');
    }
    return response.json();
  }
);

export const promoteFromWaitlist = createAsyncThunk(
  'waitlist/promoteFromWaitlist',
  async ({ waitlistId, tableId }) => {
    const response = await fetch(`/api/waitlist/${waitlistId}/promote`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ tableId })
    });
    return response.json();
  }
);

const initialState = {
  list: [],
  status: 'idle',
  error: null,
  lastPromotion: null
};

const waitlistSlice = createSlice({
  name: 'waitlist',
  initialState,
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(fetchWaitlist.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(fetchWaitlist.fulfilled, (state, action) => {
        state.status = 'succeeded';
        // Reassigning the `state` parameter itself, rather than mutating
        // a field on it (or returning a new state object) - Immer's
        // draft proxy never sees this reassignment, so the store's
        // actual state.list is left as [] and nothing renders.
        state = action.payload;
      })
      .addCase(fetchWaitlist.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.error.message;
      })
      .addCase(promoteFromWaitlist.fulfilled, (state, action) => {
        state.lastPromotion = action.payload;
      });
  }
});

export default waitlistSlice.reducer;
