import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';

export const fetchWaitTime = createAsyncThunk(
  'waitTime/fetchWaitTime',
  async (waitlistId) => {
    const response = await fetch(`/api/waitlist/${waitlistId}/wait-time`);
    if (!response.ok) {
      throw new Error('Failed to fetch wait time');
    }
    return response.json();
  }
);

const initialState = {
  waitlistId: null,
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
      .addCase(fetchWaitTime.pending, (state) => {
        state.status = 'loading';
      })
      .addCase(fetchWaitTime.fulfilled, (state, action) => {
        // Whatever response arrives last "wins", regardless of which
        // waitlistId it was requested for or when it was issued - no
        // requestId/sequence tracking, so a slow response for an older
        // request (or a different party) can overwrite a fresher one.
        state.status = 'succeeded';
        state.waitlistId = action.payload.waitlistId;
        state.estimatedMinutes = action.payload.estimatedMinutes;
      })
      .addCase(fetchWaitTime.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.error.message;
      });
  }
});

export default waitTimeSlice.reducer;
