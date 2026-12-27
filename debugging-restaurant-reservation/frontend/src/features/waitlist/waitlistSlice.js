import { createAsyncThunk, createSlice, isPending, isRejected } from '@reduxjs/toolkit';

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

export const fetchTables = createAsyncThunk(
  'waitlist/fetchTables',
  async () => {
    const response = await fetch('/api/tables');
    if (!response.ok) {
      throw new Error('Failed to fetch tables');
    }
    return response.json();
  }
);

export const promoteFromWaitlist = createAsyncThunk(
  'waitlist/promoteFromWaitlist',
  async ({ waitlistId, tableId }, { dispatch }) => {
    const response = await fetch(`/api/waitlist/${waitlistId}/promote`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ tableId })
    });
    if (!response.ok) {
      throw new Error(
        response.status === 409 ? `Table ${tableId} is already taken` : 'Failed to promote the party'
      );
    }
    dispatch(fetchWaitlist());
    dispatch(fetchTables());
    return response.json();
  }
);

export const markSeated = createAsyncThunk(
  'waitlist/markSeated',
  async (tableId, { dispatch }) => {
    const response = await fetch(`/api/tables/${tableId}/seated`, { method: 'POST' });
    if (!response.ok) {
      throw new Error('Failed to mark the party as seated');
    }
    dispatch(fetchTables());
  }
);

const initialState = {
  list: [],
  tables: [],
  status: 'idle',
  error: null,
  lastPromotion: null,
  actionError: null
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
        state.list = action.payload;
      })
      .addCase(fetchWaitlist.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.error.message;
      })
      .addCase(promoteFromWaitlist.fulfilled, (state, action) => {
        state.lastPromotion = action.payload;
      })
      .addCase(fetchTables.fulfilled, (state, action) => {
        state.tables = action.payload;
      })
      .addMatcher(isPending(promoteFromWaitlist, markSeated), (state) => {
        state.actionError = null;
      })
      .addMatcher(isRejected(promoteFromWaitlist, markSeated), (state, action) => {
        state.actionError = action.error.message;
      });
  }
});

export default waitlistSlice.reducer;
