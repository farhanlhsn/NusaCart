import { useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import useCartStore from '../stores/cartStore';
import useAddressStore from '../stores/addressStore';
import usePaymentMethodStore from '../stores/paymentMethodStore';
import AddressSelectionModal from '../components/AddressSelectionModal';
import Button from '../components/ui/Button';
import { discountAPI, unwrap, getErrorMessage } from '../services/api';
import { notify } from '../lib/notify';
import { formatRupiah } from '../utils/format';
import { computeCheckoutTotals, SHIPPING_LABEL, SHIPPING_NOTE } from '../utils/checkout';

const CARD = 'rounded-2xl border border-gray-100 bg-white p-4 shadow-md sm:p-6';

export default function CheckoutPage() {
  const navigate = useNavigate();
  const checkoutItems = useCartStore((s) => s.checkoutItems);
  const updateCheckoutQuantity = useCartStore((s) => s.updateCheckoutQuantity);
  const createOrder = useCartStore((s) => s.createOrder);
  const { addresses, fetchAddresses, loading: addressLoading, error: addressError } = useAddressStore();
  const { activePaymentMethods, fetchActivePaymentMethods, loading: methodsLoading, error: methodsError } = usePaymentMethodStore();

  const [couponCode, setCouponCode] = useState('');
  const [promo, setPromo] = useState(null); // DiscountDTO tervalidasi
  const [promoMessage, setPromoMessage] = useState('');
  const [applyingPromo, setApplyingPromo] = useState(false);
  const [chosenAddressId, setChosenAddressId] = useState(null);
  const [chosenMethodId, setChosenMethodId] = useState(null);
  const [showAddressModal, setShowAddressModal] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const submittingRef = useRef(false);
  const placedRef = useRef(false);

  // Alamat dan metode bayar dimuat sekali, tidak bergantung pada perubahan kuantitas.
  useEffect(() => {
    fetchAddresses();
    fetchActivePaymentMethods();
  }, [fetchAddresses, fetchActivePaymentMethods]);

  // Tidak ada item untuk di-checkout: kembali ke keranjang (kecuali pesanan baru saja dibuat).
  useEffect(() => {
    if (checkoutItems.length === 0 && !placedRef.current) navigate('/cart', { replace: true });
  }, [checkoutItems.length, navigate]);

  const selectedAddress = useMemo(
    () => addresses.find((a) => a.addressId === chosenAddressId) ?? addresses.find((a) => a.isUtama) ?? addresses[0] ?? null,
    [addresses, chosenAddressId],
  );
  const selectedMethod = activePaymentMethods.find((m) => m.id === chosenMethodId) ?? activePaymentMethods[0] ?? null;

  const itemsByStore = useMemo(() => {
    const groups = new Map();
    for (const item of checkoutItems) {
      const storeId = item.store?.id;
      if (!groups.has(storeId)) groups.set(storeId, { store: item.store, items: [] });
      groups.get(storeId).items.push(item);
    }
    return [...groups.entries()];
  }, [checkoutItems]);

  const totals = computeCheckoutTotals(checkoutItems, promo);

  const applyPromo = async () => {
    const code = couponCode.trim();
    if (!code) {
      setPromoMessage('Masukkan kode promo.');
      return;
    }
    setApplyingPromo(true);
    setPromoMessage('');
    try {
      const dto = unwrap(await discountAPI.getByCode(code));
      if (!dto?.valid) {
        setPromo(null);
        setPromoMessage('Kode promo tidak valid atau sudah kedaluwarsa.');
      } else {
        setPromo(dto);
        setCouponCode(dto.promoCode ?? code);
      }
    } catch (err) {
      setPromo(null);
      setPromoMessage(getErrorMessage(err, 'Kode promo tidak ditemukan.'));
    } finally {
      setApplyingPromo(false);
    }
  };

  const removePromo = () => {
    setPromo(null);
    setCouponCode('');
    setPromoMessage('');
  };

  const handleCreateOrder = async () => {
    if (submittingRef.current) return;
    if (!selectedAddress) {
      notify.error('Silakan pilih alamat pengiriman.');
      return;
    }
    if (!selectedMethod) {
      notify.error('Belum ada metode pembayaran yang tersedia.');
      return;
    }
    submittingRef.current = true;
    placedRef.current = true;
    setSubmitting(true);
    try {
      const checkout = await createOrder({
        addressId: selectedAddress.addressId,
        paymentMethodId: selectedMethod.id,
        // Promo yang belum memenuhi minimal belanja tidak dikirim; server tetap yang memutuskan.
        promoCode: promo && !totals.belowMinimum ? promo.promoCode : undefined,
      });
      navigate(`/payment/${encodeURIComponent(checkout.checkoutId)}`, { replace: true });
    } catch (err) {
      placedRef.current = false;
      submittingRef.current = false;
      setSubmitting(false);
      notify.error(getErrorMessage(err, 'Pesanan belum bisa dibuat. Silakan coba lagi.'));
    }
  };

  return (
    <div className="min-h-screen bg-gray-50 p-4">
      <div className="mx-auto max-w-7xl overflow-hidden rounded-2xl bg-white shadow-xl">
        <nav aria-label="Navigasi halaman" className="border-b border-gray-200 px-4 py-4 sm:px-6">
          <div className="flex items-center space-x-2 text-sm text-gray-600">
            <button onClick={() => navigate('/')} className="transition-colors hover:text-brand-600">Beranda</button>
            <span>|</span>
            <button onClick={() => navigate('/cart')} className="transition-colors hover:text-brand-600">Keranjang</button>
            <span>|</span>
            <span className="font-medium text-brand-600">Checkout</span>
          </div>
        </nav>

        <div className="grid grid-cols-1 gap-6 p-4 sm:p-6 lg:grid-cols-3 lg:gap-8">
          <div className="space-y-6 lg:col-span-2">
            <section className={CARD} aria-labelledby="checkout-address">
              <div className="mb-4 flex items-center justify-between">
                <h2 id="checkout-address" className="text-xl font-bold text-gray-800">Alamat Pengiriman</h2>
                <button onClick={() => setShowAddressModal(true)} className="text-sm font-medium text-blue-600 hover:text-blue-800">
                  {selectedAddress ? 'Ubah Alamat' : 'Tambah Alamat'}
                </button>
              </div>
              {addressLoading && addresses.length === 0 ? (
                <p className="text-gray-600">Memuat alamat...</p>
              ) : addressError ? (
                <p role="alert" className="text-sm text-brand-600">{addressError}</p>
              ) : selectedAddress ? (
                <div className="space-y-1">
                  <p className="font-semibold text-gray-800">{selectedAddress.namaPenerima}</p>
                  <p className="text-gray-600">{selectedAddress.phoneNumber}</p>
                  <p className="text-gray-600">
                    {selectedAddress.jalan}, {selectedAddress.kelurahan}, {selectedAddress.kecamatan}, {selectedAddress.kotaKabupaten}, {selectedAddress.provinsi} {selectedAddress.kodePos}
                  </p>
                  {selectedAddress.isUtama && <span className="inline-block rounded-full bg-green-100 px-2 py-1 text-xs text-green-800">Alamat Utama</span>}
                </div>
              ) : (
                <p className="py-2 text-gray-500">Belum ada alamat pengiriman. Tambahkan alamat untuk melanjutkan.</p>
              )}
            </section>

            <section className={CARD} aria-labelledby="checkout-items">
              <h2 id="checkout-items" className="mb-4 text-xl font-bold text-gray-800">Produk Dipesan</h2>
              <div className="space-y-6">
                {itemsByStore.map(([storeId, group]) => (
                  <div key={storeId} className="overflow-hidden rounded-xl border border-gray-200">
                    <div className="border-b border-gray-200 bg-gray-50 p-4">
                      <button onClick={() => navigate(`/toko/${storeId}`)} className="text-lg font-bold text-gray-800 hover:text-brand-600">
                        {group.store?.name}
                      </button>
                      {group.store?.location && <p className="text-sm text-gray-500">{group.store.location}</p>}
                    </div>
                    <ul className="space-y-3 p-4">
                      {group.items.map((item) => (
                        <li key={item.id} className="flex flex-col gap-3 rounded-lg border border-gray-200 p-3 sm:flex-row sm:items-center sm:justify-between">
                          <div className="flex items-center gap-3">
                            <img loading="lazy" src={item.image} alt={item.name} className="h-16 w-16 rounded-lg object-cover" />
                            <div>
                              <p className="font-semibold text-gray-800">{item.name}</p>
                              <p className="text-sm text-gray-600">{formatRupiah(item.price)}</p>
                            </div>
                          </div>
                          <div className="flex items-center justify-between gap-4 sm:justify-end">
                            <div className="flex items-center rounded-lg border">
                              <button aria-label={`Kurangi jumlah ${item.name}`} onClick={() => updateCheckoutQuantity(item.id, -1)} className="px-3 py-1 text-lg hover:bg-gray-100">−</button>
                              <span className="border-x px-3 py-1" aria-label={`Jumlah ${item.name}`}>{item.qty}</span>
                              <button aria-label={`Tambah jumlah ${item.name}`} onClick={() => updateCheckoutQuantity(item.id, 1)} className="px-3 py-1 text-lg hover:bg-gray-100">+</button>
                            </div>
                            <span className="font-bold">{formatRupiah(item.price * item.qty)}</span>
                          </div>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>
            </section>
          </div>

          <div className="space-y-6">
            <section className={CARD} aria-labelledby="checkout-method">
              <h2 id="checkout-method" className="mb-4 text-xl font-bold text-gray-800">Metode Pembayaran</h2>
              {methodsLoading && activePaymentMethods.length === 0 ? (
                <p className="text-gray-600">Memuat metode pembayaran...</p>
              ) : methodsError ? (
                <p role="alert" className="text-sm text-brand-600">{methodsError}</p>
              ) : activePaymentMethods.length === 0 ? (
                <p className="text-sm text-gray-600">Belum ada metode pembayaran yang tersedia.</p>
              ) : (
                <fieldset className="space-y-2">
                  <legend className="sr-only">Pilih metode pembayaran</legend>
                  {activePaymentMethods.map((method) => (
                    <label key={method.id} className="flex cursor-pointer items-start gap-3 rounded-lg border border-gray-200 p-3 has-[:checked]:border-brand-600 has-[:checked]:bg-brand-50">
                      <input
                        type="radio"
                        name="paymentMethod"
                        value={method.id}
                        checked={selectedMethod?.id === method.id}
                        onChange={() => setChosenMethodId(method.id)}
                        className="mt-1"
                      />
                      <span>
                        <span className="block font-medium text-gray-800">{method.name}</span>
                        {method.description && <span className="block text-sm text-gray-500">{method.description}</span>}
                      </span>
                    </label>
                  ))}
                </fieldset>
              )}
            </section>

            <section className={CARD} aria-labelledby="checkout-promo">
              <h2 id="checkout-promo" className="mb-4 text-xl font-bold text-gray-800">Kode Promo</h2>
              {promo ? (
                <div className="rounded-lg border border-green-200 bg-green-50 p-4">
                  <div className="flex items-center justify-between gap-3">
                    <div>
                      <p className="text-sm font-medium text-green-800">Kode: {promo.promoCode}</p>
                      <p className="text-sm text-green-700">Diskon {promo.discountPercentage}%</p>
                      {totals.belowMinimum && (
                        <p className="mt-1 text-sm text-amber-700">Belum berlaku: minimal belanja {formatRupiah(totals.minPurchase)}.</p>
                      )}
                    </div>
                    <Button size="sm" variant="secondary" onClick={removePromo}>Hapus</Button>
                  </div>
                </div>
              ) : (
                <>
                  <div className="flex gap-2">
                    <input
                      type="text"
                      aria-label="Kode promo"
                      placeholder="Masukkan kode promo"
                      value={couponCode}
                      onChange={(e) => setCouponCode(e.target.value.toUpperCase())}
                      onKeyDown={(e) => e.key === 'Enter' && applyPromo()}
                      className="min-w-0 flex-1 rounded-lg border border-gray-300 px-4 py-2 focus:outline-none focus:ring-2 focus:ring-brand-600"
                    />
                    <Button onClick={applyPromo} disabled={!couponCode.trim()} loading={applyingPromo}>Terapkan</Button>
                  </div>
                  {promoMessage && <p role="alert" className="mt-2 text-sm text-brand-600">{promoMessage}</p>}
                </>
              )}
            </section>

            <section className={CARD} aria-labelledby="checkout-summary">
              <h2 id="checkout-summary" className="sr-only">Ringkasan pembayaran</h2>
              <dl className="space-y-3">
                <div className="flex justify-between"><dt>Subtotal</dt><dd>{formatRupiah(totals.subtotal)}</dd></div>
                <div className="flex justify-between gap-4"><dt>{SHIPPING_LABEL}</dt><dd className="text-right text-sm text-gray-600">{SHIPPING_NOTE}</dd></div>
                {totals.discount > 0 && (
                  <div className="flex justify-between text-green-700"><dt>Diskon Promo (perkiraan)</dt><dd>-{formatRupiah(totals.discount)}</dd></div>
                )}
                <div className="flex justify-between border-t pt-3 text-lg font-bold"><dt>Total</dt><dd>{formatRupiah(totals.total)}</dd></div>
              </dl>
              {promo && <p className="mt-2 text-xs text-gray-500">Diskon dan total akhir dihitung server saat pesanan dibuat.</p>}
              <Button className="mt-6 w-full" size="lg" onClick={handleCreateOrder} loading={submitting} disabled={!selectedAddress || !selectedMethod}>
                Buat Pesanan
              </Button>
            </section>
          </div>
        </div>
      </div>

      <AddressSelectionModal
        isOpen={showAddressModal}
        onClose={() => setShowAddressModal(false)}
        onSelectAddress={(address) => setChosenAddressId(address.addressId)}
        selectedAddressId={selectedAddress?.addressId}
      />
    </div>
  );
}
