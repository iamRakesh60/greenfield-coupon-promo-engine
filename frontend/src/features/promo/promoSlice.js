import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import { request } from '../../api/client';

export const fetchPromo = createAsyncThunk('promo/fetch', async (code, { rejectWithValue }) => {
  const result = await request(`/promo-codes/${encodeURIComponent(code)}`);
  return result.ok ? result.data : rejectWithValue(result.error);
});

export const createPromo = createAsyncThunk(
  'promo/create',
  async ({ code, maxRedemptions }, { rejectWithValue }) => {
    const result = await request('/promo-codes', { code, maxRedemptions });
    return result.ok ? result.data : rejectWithValue(result.error);
  }
);

const initialState = {
  code: 'SAVE50',
  details: null,
  error: null,
  createError: null,
  latestRequestId: null
};

const promoSlice = createSlice({
  name: 'promo',
  initialState,
  reducers: {
    codeSelected: (state, action) => {
      state.code = action.payload;
      state.details = null;
      state.error = null;
      state.createError = null;
      // Orphans any request still in flight for the previous code.
      state.latestRequestId = null;
    }
  },
  extraReducers: (builder) => {
    builder
      .addCase(fetchPromo.pending, (state, action) => {
        if (action.meta.arg === state.code) {
          state.latestRequestId = action.meta.requestId;
        }
      })
      // Responses can arrive out of order, so only the newest request may
      // update the count. Otherwise it could jump back to an older number.
      .addCase(fetchPromo.fulfilled, (state, action) => {
        if (action.meta.requestId !== state.latestRequestId) return;
        state.details = action.payload;
        state.error = null;
      })
      .addCase(fetchPromo.rejected, (state, action) => {
        if (action.meta.requestId !== state.latestRequestId) return;
        state.error = action.payload;
        // Keep the last known count through an outage, but not for a missing code.
        if (action.payload?.error === 'CODE_NOT_FOUND') state.details = null;
      })
      .addCase(createPromo.fulfilled, (state, action) => {
        state.code = action.payload.code;
        state.details = action.payload;
        state.error = null;
        state.createError = null;
        state.latestRequestId = null;
      })
      .addCase(createPromo.rejected, (state, action) => {
        state.createError = action.payload;
      });
  }
});

export const { codeSelected } = promoSlice.actions;
export default promoSlice.reducer;
