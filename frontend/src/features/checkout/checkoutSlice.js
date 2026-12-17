import { createAsyncThunk, createSlice } from '@reduxjs/toolkit';
import { request } from '../../api/client';
import { fetchPromo } from '../promo/promoSlice';

// Sends every order at the same time, then refreshes the count once.
export const submitOrders = createAsyncThunk('checkout/submit', async ({ promoCode, orders }, { dispatch, getState }) => {
  await Promise.all(
    orders.map(async (order) => {
      const result = await request('/checkout', { ...order, promoCode });
      dispatch(orderFinished({ ...order, outcome: result.ok ? 'ACCEPTED' : result.error.error }));
    })
  );
  if (getState().promo.code === promoCode) {
    await dispatch(fetchPromo(promoCode));
  }
});

const initialState = {
  inFlight: 0,
  totals: {},
  last: null
};

const checkoutSlice = createSlice({
  name: 'checkout',
  initialState,
  reducers: {
    orderFinished: (state, action) => {
      const { outcome } = action.payload;
      state.inFlight -= 1;
      state.totals[outcome] = (state.totals[outcome] ?? 0) + 1;
      state.last = action.payload;
    },
    resultsCleared: (state) => {
      state.totals = {};
      state.last = null;
    }
  },
  extraReducers: (builder) => {
    builder.addCase(submitOrders.pending, (state, action) => {
      state.inFlight += action.meta.arg.orders.length;
    });
  }
});

export const { orderFinished, resultsCleared } = checkoutSlice.actions;
export default checkoutSlice.reducer;
