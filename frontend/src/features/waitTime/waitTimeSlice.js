import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';

export const fetchWaitTime = createAsyncThunk(
  'waitTime/fetchWaitTime',
  async (waitlistId) => {
    const response = await fetch(`/api/waitlist/${waitlistId}/wait-time`);
    if (!response.ok) {
      throw new Error('Failed to fetch wait time');
    }
    return response.json();
  },
  {
    // Skip a poll while the previous one for the same party is still running.
    condition: (waitlistId, { getState }) => {
      const { waitTime } = getState();
      return !(waitTime.status === 'loading' && waitTime.waitlistId === waitlistId);
    }
  }
);

const initialState = {
  waitlistId: null,
  requestId: null,
  estimatedMinutes: null,
  status: 'idle',
  error: null
};

const waitTimeSlice = createSlice({
  name: 'waitTime',
  initialState,
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(fetchWaitTime.pending, (state, action) => {
        if (state.waitlistId !== action.meta.arg) {
          state.waitlistId = action.meta.arg;
          state.estimatedMinutes = null;
        }
        state.requestId = action.meta.requestId;
        state.status = 'loading';
      })
      .addCase(fetchWaitTime.fulfilled, (state, action) => {
        // Only the newest request may update the estimate; a late response
        // may belong to another party or be out of date.
        if (action.meta.requestId !== state.requestId) return;
        state.status = 'succeeded';
        state.estimatedMinutes = action.payload.estimatedMinutes;
      })
      .addCase(fetchWaitTime.rejected, (state, action) => {
        if (action.meta.requestId !== state.requestId) return;
        state.status = 'failed';
        state.error = action.error.message;
      });
  }
});

export default waitTimeSlice.reducer;
