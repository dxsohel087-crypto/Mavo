import { useEffect, useMemo, useState, type FormEvent } from "react";
import { supabase } from "./lib/supabase";
import bangladeshLocations from "./data/bangladesh-locations.json";

type LocationDistrict = { id: string; bn: string; en: string; upazilas: Array<{ bn: string; en: string }> };
import {
  ArrowRight, Bell, Check, ChevronDown, Heart, Menu, Search,
  SlidersHorizontal, Store, UserRound, X, MessageCircle,
  Home, Compass, Plus, MapPin, ShieldCheck
} from "lucide-react";

type Product = {
  id: string | number;
  name: string;
  nameBn: string;
  price: number;
  category: string;
  categoryBn: string;
  seller: string;
  location: string;
  tone: string;
  symbol: string;
  badge?: string;
};

const products: Product[] = [
  { id: 1, name: "Handcrafted jute tote", nameBn: "হাতে তৈরি পাটের ব্যাগ", price: 650, category: "Fashion", categoryBn: "ফ্যাশন", seller: "Rangpur Crafts", location: "Rangpur", tone: "sand", symbol: "👜", badge: "Local made" },
  { id: 2, name: "Classic cotton panjabi", nameBn: "ক্লাসিক সুতি পাঞ্জাবি", price: 1250, category: "Fashion", categoryBn: "ফ্যাশন", seller: "Deshi Wear", location: "Dhaka", tone: "blue", symbol: "👔" },
  { id: 3, name: "Terracotta flower vase", nameBn: "মাটির ফুলদানি", price: 480, category: "Home", categoryBn: "ঘর সাজানো", seller: "Mrittika Studio", location: "Dinajpur", tone: "clay", symbol: "🏺", badge: "Handmade" },
  { id: 4, name: "Wireless earbuds", nameBn: "ওয়্যারলেস ইয়ারবাড", price: 1890, category: "Electronics", categoryBn: "ইলেকট্রনিক্স", seller: "Gadget Point", location: "Dhaka", tone: "mint", symbol: "🎧" },
  { id: 5, name: "Nakshi kantha", nameBn: "নকশি কাঁথা", price: 2200, category: "Home", categoryBn: "ঘর সাজানো", seller: "Maa's Stitch", location: "Jessore", tone: "rose", symbol: "🧵", badge: "Popular" },
  { id: 6, name: "Organic honey 500g", nameBn: "খাঁটি মধু ৫০০ গ্রাম", price: 550, category: "Food", categoryBn: "খাবার", seller: "Pure Village", location: "Sylhet", tone: "honey", symbol: "🍯" },
  { id: 7, name: "Minimal wrist watch", nameBn: "মিনিমাল হাতঘড়ি", price: 1450, category: "Electronics", categoryBn: "ইলেকট্রনিক্স", seller: "Time House", location: "Chattogram", tone: "slate", symbol: "⌚" },
  { id: 8, name: "Bamboo desk organizer", nameBn: "বাঁশের ডেস্ক অর্গানাইজার", price: 390, category: "Home", categoryBn: "ঘর সাজানো", seller: "Green Craft", location: "Rangpur", tone: "leaf", symbol: "🎍" },
];

const categories = [
  { en: "All", bn: "সব পণ্য", icon: "✦" },
  { en: "Fashion", bn: "ফ্যাশন", icon: "✳" },
  { en: "Electronics", bn: "ইলেকট্রনিক্স", icon: "⌁" },
  { en: "Home", bn: "ঘর সাজানো", icon: "⌂" },
  { en: "Food", bn: "খাবার", icon: "❋" },
];

const money = (amount: number) => new Intl.NumberFormat("en-BD").format(amount);

export default function App() {
  const [language, setLanguage] = useState<"bn" | "en">("bn");
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("All");
  const [saved, setSaved] = useState<Array<string | number>>([]);
  const [activeTab, setActiveTab] = useState("Home");
  const [menuOpen, setMenuOpen] = useState(false);
  const [notice, setNotice] = useState("");
  const [account, setAccount] = useState<{ id: string; email?: string; name?: string; avatar?: string } | null>(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const [inboxOpen, setInboxOpen] = useState(false);
  const [conversations, setConversations] = useState<Array<{ id: string; buyer_id: string; seller_id: string; product_id: string | null; created_at: string }>>([]);
  const [activeConversationId, setActiveConversationId] = useState("");
  const [messages, setMessages] = useState<Array<{ id: string; sender_id: string; body: string; created_at: string }>>([]);
  const [chatDraft, setChatDraft] = useState("");
  const [inboxLoading, setInboxLoading] = useState(false);
  const [messageSending, setMessageSending] = useState(false);
  const [liveProducts, setLiveProducts] = useState<Product[] | null>(null);
  const [sellerFormOpen, setSellerFormOpen] = useState(false);
  const [sellerBusinessName, setSellerBusinessName] = useState("");
  const [sellerPhone, setSellerPhone] = useState("");
  const [sellerDistrict, setSellerDistrict] = useState("");
  const [sellerOwnerName, setSellerOwnerName] = useState("");
  const [sellerBusinessType, setSellerBusinessType] = useState("individual");
  const [sellerCategories, setSellerCategories] = useState("");
  const [sellerDescription, setSellerDescription] = useState("");
  const [sellerAddress, setSellerAddress] = useState("");
  const [sellerUpazila, setSellerUpazila] = useState("");
  const [sellerTradeLicense, setSellerTradeLicense] = useState("not_required");
  const [sellerOnlineUrl, setSellerOnlineUrl] = useState("");
  const [sellerFulfillment, setSellerFulfillment] = useState("both");
  const [sellerReturnPolicy, setSellerReturnPolicy] = useState("");
  const [sellerExpectedOrders, setSellerExpectedOrders] = useState("1-10");
  const [sellerAgreement, setSellerAgreement] = useState(false);
  const [sellerSubmitting, setSellerSubmitting] = useState(false);
  const [sellerFormError, setSellerFormError] = useState("");
  const [sellerPaymentOpen, setSellerPaymentOpen] = useState(false);
  const [sellerReviewNoticeOpen, setSellerReviewNoticeOpen] = useState(false);
  const [sellerApplicationId, setSellerApplicationId] = useState("");
  const [sellerPaymentProvider, setSellerPaymentProvider] = useState<"bkash" | "nagad">("bkash");
  const [sellerTransactionId, setSellerTransactionId] = useState("");
  const [sellerPaymentSubmitting, setSellerPaymentSubmitting] = useState(false);
  // Public payment destination approved by the owner for display on MAVO.
  const publicSellerPaymentNumber = "01796314397";
  const sellerPaymentNumbers = { bkash: publicSellerPaymentNumber, nagad: publicSellerPaymentNumber };

  const bn = language === "bn";
  const locationDistricts = bangladeshLocations as LocationDistrict[];
  const selectedLocationDistrict = locationDistricts.find((item) => item.bn === sellerDistrict);

  useEffect(() => {
    if (!supabase) return;
    let active = true;
    const { data: { subscription } } = supabase.auth.onAuthStateChange((_event, session) => {
      setAccount(session?.user ? { id: session.user.id, email: session.user.email, name: session.user.user_metadata?.full_name ?? session.user.user_metadata?.name, avatar: session.user.user_metadata?.avatar_url ?? session.user.user_metadata?.picture } : null);
    });
    void supabase.auth.getUser().then(({ data }) => {
      if (active) setAccount(data.user ? { id: data.user.id, email: data.user.email, name: data.user.user_metadata?.full_name ?? data.user.user_metadata?.name, avatar: data.user.user_metadata?.avatar_url ?? data.user.user_metadata?.picture } : null);
    });
    void supabase
      .from("products")
      .select("id,name,description,selling_price_bdt,stores(name,district),categories(name_en,name_bn)")
      .eq("status", "active")
      .order("created_at", { ascending: false })
      .then(({ data, error }) => {
        if (!active || error || !data) return;
        const tones = ["sand", "blue", "clay", "mint", "rose", "honey", "slate", "leaf"];
        const rows = data as Array<any>;
        setLiveProducts(rows.map((row, index) => ({
          id: row.id,
          name: row.name,
          nameBn: row.name,
          price: Number(row.selling_price_bdt),
          category: row.categories?.name_en ?? "Other",
          categoryBn: row.categories?.name_bn ?? "অন্যান্য",
          seller: row.stores?.name ?? "MAVO seller",
          location: row.stores?.district ?? "Bangladesh",
          tone: tones[index % tones.length],
          symbol: "📦",
        })));
      });
  return () => { active = false; subscription.unsubscribe(); };
  }, []);

  useEffect(() => {
    if (!supabase || !account) { setSaved([]); return; }
    void supabase.from("wishlists").select("product_id").eq("user_id", account.id)
      .then(({ data }) => { if (data) setSaved(data.map((row) => row.product_id)); });
  }, [account]);

  const catalog = liveProducts ?? products;
  const filtered = useMemo(() => catalog.filter((product) => {
    const text = (product.name + " " + product.nameBn + " " + product.seller).toLowerCase();
    return (category === "All" || product.category === category) && text.includes(query.toLowerCase());
  }), [catalog, category, query]);

  const toggleSaved = async (id: string | number) => {
    const alreadySaved = saved.includes(id);
    setSaved((items) => alreadySaved ? items.filter((item) => item !== id) : [...items, id]);
    if (supabase && account && typeof id === "string") {
      if (alreadySaved) await supabase.from("wishlists").delete().eq("user_id", account.id).eq("product_id", id);
      else await supabase.from("wishlists").insert({ user_id: account.id, product_id: id });
    }
  };

  const signIn = async () => {
    if (!supabase) { announce(bn ? "লগইন চালু করতে Supabase কনফিগারেশন প্রয়োজন।" : "Supabase configuration is required to enable sign-in."); return; }
    if (account) {
      await supabase.auth.signOut();
      setAccount(null);
      setProfileOpen(false);
      return;
    }
    const { error } = await supabase.auth.signInWithOAuth({ provider: "google", options: { redirectTo: window.location.origin } });
    if (error) announce(error.message);
  };
  const announce = (message: string) => {
    setNotice(message);
    window.setTimeout(() => setNotice(""), 2600);
  };

  const loadConversations = async () => {
    if (!supabase || !account) return;
    setInboxLoading(true);
    const { data, error } = await supabase
      .from("conversations")
      .select("id,buyer_id,seller_id,product_id,created_at")
      .or(`buyer_id.eq.${account.id},seller_id.eq.${account.id}`)
      .order("created_at", { ascending: false });
    setInboxLoading(false);
    if (error) { announce((bn ? "ইনবক্স লোড হয়নি: " : "Could not load inbox: ") + error.message); return; }
    const rows = (data ?? []) as Array<{ id: string; buyer_id: string; seller_id: string; product_id: string | null; created_at: string }>;
    setConversations(rows);
    if (rows.length && !rows.some((row) => row.id === activeConversationId)) {
      setActiveConversationId(rows[0].id);
      await loadMessages(rows[0].id);
    } else if (!rows.length) {
      setActiveConversationId("");
      setMessages([]);
    }
  };

  const loadMessages = async (conversationId: string) => {
    if (!supabase || !account) return;
    const { data, error } = await supabase
      .from("messages")
      .select("id,sender_id,body,created_at")
      .eq("conversation_id", conversationId)
      .order("created_at", { ascending: true });
    if (error) { announce((bn ? "মেসেজ লোড হয়নি: " : "Could not load messages: ") + error.message); return; }
    setMessages((data ?? []) as Array<{ id: string; sender_id: string; body: string; created_at: string }>);
  };

  const startConversation = async (productId: string | number) => {
    if (typeof productId !== "string") {
      announce(bn ? "এটি নমুনা পণ্য। বাস্তব বিক্রেতাকে মেসেজ করতে প্রকাশিত পণ্য বেছে নিন।" : "This is a sample item. Choose a live product to message its seller.");
      return;
    }
    if (!supabase) { announce(bn ? "MAVO সার্ভার সংযুক্ত নেই।" : "MAVO backend is not configured."); return; }
    if (!account) { announce(bn ? "মেসেজ করতে আগে Google দিয়ে লগইন করুন।" : "Sign in with Google to message the seller."); void signIn(); return; }
    const { data, error } = await supabase.rpc("start_product_conversation", { p_product_id: productId });
    if (error) { announce((bn ? "কথোপকথন শুরু হয়নি: " : "Could not start conversation: ") + error.message); return; }
    const conversationId = String(data);
    setInboxOpen(true);
    setActiveConversationId(conversationId);
    await loadMessages(conversationId);
    await loadConversations();
  };

  const sendChatMessage = async () => {
    if (!supabase || !account || !activeConversationId || !chatDraft.trim() || messageSending) return;
    setMessageSending(true);
    const { error } = await supabase.from("messages").insert({
      conversation_id: activeConversationId,
      sender_id: account.id,
      body: chatDraft.trim(),
    });
    setMessageSending(false);
    if (error) { announce((bn ? "মেসেজ পাঠানো যায়নি: " : "Message could not be sent: ") + error.message); return; }
    setChatDraft("");
    await loadMessages(activeConversationId);
  };
  const startSellerApplication = () => {
    if (!supabase) {
      announce(bn ? "বিক্রেতা আবেদন চালু করতে আগে MAVO Backend সংযোগ প্রয়োজন।" : "Connect the MAVO backend before applying as a seller.");
      return;
    }
    if (!account) {
      announce(bn ? "আবেদন করতে আগে Google দিয়ে লগইন করুন।" : "Please sign in with Google before applying.");
      void signIn();
      return;
    }
    setSellerFormOpen(true);
  };

  const submitSellerApplication = async () => {
    setSellerFormError("");
    if (sellerSubmitting) return;
    const requiredFields: Array<[string, string]> = [
      [sellerOwnerName, bn ? "মালিকের নাম" : "Owner name"],
      [sellerBusinessName, bn ? "দোকানের নাম" : "Store name"],
      [sellerPhone, bn ? "মোবাইল নম্বর" : "Phone number"],
      [sellerBusinessType, bn ? "ব্যবসার ধরন" : "Business type"],
      [sellerCategories, bn ? "পণ্যের ক্যাটাগরি" : "Product category"],
      [sellerDescription, bn ? "ব্যবসার বিবরণ" : "Business description"],
      [sellerAddress, bn ? "দোকানের ঠিকানা" : "Store address"],
      [sellerDistrict, bn ? "জেলা" : "District"],
      [sellerUpazila, bn ? "উপজেলা" : "Upazila"],
      [sellerTradeLicense, bn ? "ট্রেড লাইসেন্সের অবস্থা" : "Trade licence status"],
      [sellerFulfillment, bn ? "ডেলিভারি পদ্ধতি" : "Delivery method"],
      [sellerExpectedOrders, bn ? "মাসিক অর্ডার ক্ষমতা" : "Monthly order capacity"],
      [sellerReturnPolicy, bn ? "রিটার্ন নীতি" : "Return policy"],
    ];
    const missingLabels = requiredFields.filter(([value]) => !String(value).trim()).map(([, label]) => label);
    const validUpazila = selectedLocationDistrict?.upazilas.some((item) => item.bn === sellerUpazila) ?? false;
    if (!validUpazila && !missingLabels.includes(bn ? "উপজেলা" : "Upazila")) missingLabels.push(bn ? "সঠিক উপজেলা" : "Valid upazila");
    if (!sellerAgreement) missingLabels.push(bn ? "নীতিমালায় সম্মতি" : "Seller agreement");
    if (missingLabels.length) {
      setSellerFormError((bn ? "এই তথ্যগুলো ঠিক করুন: " : "Please complete or correct: ") + missingLabels.join(", "));
      return;
    }
    if (!supabase) {
      announce(bn ? "MAVO সার্ভারের সঙ্গে সংযোগ নেই। পেজ রিফ্রেশ করে আবার চেষ্টা করুন।" : "MAVO server is not connected. Refresh the page and try again.");
      return;
    }
    if (!account) {
      announce(bn ? "আপনার লগইন সেশন শেষ হয়েছে। আবার Google দিয়ে লগইন করুন।" : "Your sign-in session has expired. Please sign in with Google again.");
      return;
    }

    setSellerSubmitting(true);
    try {
      const { data: application, error } = await supabase.from("seller_applications").insert({
        user_id: account.id,
        business_name: sellerBusinessName.trim(),
        contact_phone: sellerPhone.trim(),
        district: sellerDistrict.trim(),
        owner_full_name: sellerOwnerName.trim(),
        business_type: sellerBusinessType,
        product_categories: sellerCategories.trim(),
        business_description: sellerDescription.trim(),
        business_address: sellerAddress.trim(),
        upazila: sellerUpazila.trim(),
        trade_license_status: sellerTradeLicense,
        online_presence_url: sellerOnlineUrl.trim() || null,
        fulfillment_method: sellerFulfillment,
        return_policy: sellerReturnPolicy.trim(),
        expected_monthly_orders: sellerExpectedOrders,
        seller_agreement_accepted: sellerAgreement,
      }).select("id").single();

      if (error) {
        const duplicate = error.code === "23505";
        const message = duplicate
          ? (bn ? "আপনার একটি আবেদন আগে থেকেই জমা আছে।" : "You already have an open seller application.")
          : (bn ? "আবেদন জমা হয়নি: " + error.message : "Application was not submitted: " + error.message);
        setSellerFormError(message);
        return;
      }
      if (!application?.id) {
        setSellerFormError(bn ? "আবেদন আইডি পাওয়া যায়নি। আবার চেষ্টা করুন।" : "Application ID was not returned. Please try again.");
        return;
      }

      setSellerFormOpen(false);
      setSellerApplicationId(application.id);
      setSellerPaymentOpen(true);
      setSellerBusinessName("");
      setSellerPhone("");
      setSellerDistrict("");
      setSellerOwnerName("");
      setSellerBusinessType("individual");
      setSellerCategories("");
      setSellerDescription("");
      setSellerAddress("");
      setSellerUpazila("");
      setSellerTradeLicense("not_required");
      setSellerOnlineUrl("");
      setSellerFulfillment("both");
      setSellerReturnPolicy("");
      setSellerExpectedOrders("1-10");
      setSellerAgreement(false);
      announce(bn
        ? "আবেদন জমা হয়েছে। এখন bKash/Nagad-এ ৳৯৯ পাঠিয়ে Transaction ID জমা দিন।"
        : "Application submitted. Send ৳99 via bKash/Nagad and submit the transaction ID.");
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error);
      setSellerFormError((bn ? "সার্ভার সমস্যার কারণে আবেদন জমা হয়নি: " : "Application failed because of a server error: ") + message);
    } finally {
      setSellerSubmitting(false);
    }
  };


  const submitSellerPaymentReference = async (event: FormEvent<HTMLFormElement>) => {
  event.preventDefault();
  if (!supabase || !sellerApplicationId || sellerPaymentSubmitting) return;
  if (!sellerPaymentNumbers[sellerPaymentProvider]?.trim()) { announce(bn ? "MAVO-এর অফিসিয়াল পেমেন্ট নম্বর সেট করা হয়নি।" : "MAVO payment number is not configured."); return; }
  setSellerPaymentSubmitting(true);
  const { error } = await supabase.rpc("submit_seller_verification_reference", { p_application_id: sellerApplicationId, p_provider: sellerPaymentProvider, p_transaction_id: sellerTransactionId.trim() });
  setSellerPaymentSubmitting(false);
  if (error) { announce((bn ? "জমা হয়নি: " : "Not submitted: ") + error.message); return; }
  setSellerPaymentOpen(false); setSellerApplicationId(""); setSellerTransactionId("");
  setSellerReviewNoticeOpen(true);
  };

  return (
    <div className="app-shell">
      <div className="top-strip"><span><ShieldCheck size={13} /> {bn ? "বাংলাদেশের জন্য তৈরি একটি মার্কেটপ্লেস" : "A marketplace made for Bangladesh"}</span><span>বাংলাদেশ · BDT ৳</span></div>
      <header className="header">
        <a className="brand" href="#" onClick={() => setActiveTab("Home")} aria-label="MAVO home"><span className="brand-mark">M</span><span>MAVO<small>MADE FOR BANGLADESH.</small></span></a>
        <div className="desktop-search"><Search size={18} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder={bn ? "আপনি কী খুঁজছেন?" : "What are you looking for?"} /><button onClick={() => setCategory("All")}>{bn ? "খুঁজুন" : "Search"}</button></div>
        <div className="header-actions">
          <button className="language-btn" onClick={() => setLanguage(bn ? "en" : "bn")}>{bn ? "EN" : "বাংলা"} <ChevronDown size={14} /></button>
          <button className="icon-btn desktop-only" aria-label="Notifications" onClick={() => announce(bn ? "নোটিফিকেশন শিগগিরই আসছে" : "Notifications are coming soon")}><Bell size={19} /></button>
          <button className="login-btn" onClick={signIn}><UserRound size={17} /> {account ? (bn ? "লগআউট" : "Sign out") : (bn ? "Google লগইন" : "Google sign in")}</button>
          <button className="mobile-menu icon-btn" onClick={() => setMenuOpen(!menuOpen)} aria-label="Toggle menu">{menuOpen ? <X /> : <Menu />}</button>
        </div>
      </header>

      {menuOpen && <div className="mobile-menu-panel"><button onClick={signIn}>{account ? (bn ? "লগআউট" : "Sign out") : (bn ? "Google লগইন" : "Google sign in")}</button><button onClick={startSellerApplication}>{bn ? "বিক্রেতা হন" : "Become a seller"}</button></div>}

      <main>
        <section className="hero">
          <div className="hero-copy"><div className="eyebrow"><span className="live-dot" /> {bn ? "বাংলাদেশি পণ্য, বাংলাদেশি বিক্রেতা" : "Bangladeshi products, local sellers"}</div><h1>{bn ? <>দেশের পণ্য,<br /><em>দেশের মানুষের</em> জন্য।</> : <>Local finds.<br /><em>Made for you.</em></>}</h1><p>{bn ? "বাংলাদেশের বিশ্বস্ত বিক্রেতাদের কাছ থেকে পছন্দের পণ্য খুঁজে নিন। এক জায়গায়, সহজে।" : "Discover products from independent sellers across Bangladesh. All in one place."}</p><div className="hero-actions"><button className="primary-btn" onClick={() => document.getElementById("discover")?.scrollIntoView({ behavior: "smooth" })}>{bn ? "পণ্য দেখুন" : "Explore products"} <ArrowRight size={17} /></button><button className="text-btn" onClick={startSellerApplication}>{bn ? "বিক্রেতা হিসেবে যোগ দিন" : "Start selling"} <ArrowRight size={15} /></button></div><div className="hero-trust"><span><Check size={14} /> {bn ? "স্থানীয় বিক্রেতা" : "Local sellers"}</span><span><Check size={14} /> {bn ? "বাংলাদেশি টাকা" : "BDT pricing"}</span><span><Check size={14} /> {bn ? "সহজ কেনাকাটা" : "Easy shopping"}</span></div></div>
          <div className="hero-art"><div className="hero-orbit orbit-one" /><div className="hero-orbit orbit-two" /><div className="hero-card card-back"><span>✳</span><small>LOCAL FINDS</small></div><div className="hero-card card-front"><div className="hero-card-icon">🛍️</div><strong>MAVO</strong><small>MADE FOR BANGLADESH</small></div><div className="floating-tag tag-top"><span>✦</span> {bn ? "দেশি পছন্দ" : "Deshi picks"}</div><div className="floating-tag tag-bottom"><MapPin size={14} /> {bn ? "সারা বাংলাদেশ" : "Across Bangladesh"}</div></div>
        </section>

        <section className="benefit-row"><div><span className="benefit-icon"><Store size={19} /></span><span><b>{bn ? "স্থানীয় স্টোর" : "Local stores"}</b><small>{bn ? "দেশের বিক্রেতাদের খুঁজুন" : "Discover sellers near you"}</small></span></div><div><span className="benefit-icon"><ShieldCheck size={19} /></span><span><b>{bn ? "বিশ্বস্ত কেনাকাটা" : "Shop with confidence"}</b><small>{bn ? "বিক্রেতা আবেদন যাচাই করা হয়" : "Seller applications are reviewed"}</small></span></div><div><span className="benefit-icon"><MessageCircle size={19} /></span><span><b>{bn ? "সরাসরি যোগাযোগ" : "Direct connection"}</b><small>{bn ? "বিক্রেতার সঙ্গে কথা বলুন" : "Talk to sellers directly"}</small></span></div></section>

        <section className="discover-section" id="discover">
          <div className="section-heading"><div><div className="eyebrow muted">{bn ? "আপনার জন্য বাছাই করা" : "CURATED FOR YOU"}</div><h2>{bn ? "পণ্য আবিষ্কার করুন" : "Discover products"}</h2><p>{bn ? "বাংলাদেশের বিভিন্ন বিক্রেতার পছন্দের পণ্য" : "Find something special from local sellers."}</p></div><button className="filter-btn" onClick={() => { setCategory("All"); setQuery(""); }}><SlidersHorizontal size={16} /> {bn ? "ফিল্টার রিসেট" : "Reset filters"}</button></div>
          <div className="mobile-search"><Search size={18} /><input value={query} onChange={(e) => setQuery(e.target.value)} placeholder={bn ? "পণ্য খুঁজুন..." : "Search products..."} /></div>
          <div className="category-list">{categories.map((item) => <button key={item.en} className={category === item.en ? "category-chip selected" : "category-chip"} onClick={() => setCategory(item.en)}><span>{item.icon}</span>{bn ? item.bn : item.en}</button>)}</div>
          <div className="product-grid">{filtered.map((product, index) => <article className="product-card" key={product.id}><div className={"product-art " + product.tone}><span className="product-symbol">{product.symbol}</span>{product.badge && <span className="product-badge">{product.badge}</span>}<button className={saved.includes(product.id) ? "save-btn saved" : "save-btn"} onClick={() => toggleSaved(product.id)} aria-label="Save product"><Heart size={17} fill={saved.includes(product.id) ? "currentColor" : "none"} /></button><span className="art-number">0{index + 1}</span></div><div className="product-info"><span className="product-category">{bn ? product.categoryBn : product.category}</span><h3>{bn ? product.nameBn : product.name}</h3><div className="product-price">৳{money(product.price)}</div><div className="seller-line"><span className="seller-avatar">{product.seller.charAt(0)}</span><span>{product.seller}</span><span className="seller-location"><MapPin size={11} />{product.location}</span></div><button type="button" className="text-btn" style={{ color: "#1677ff", marginTop: 10 }} onClick={() => { void startConversation(product.id); }}><MessageCircle size={14} />{bn ? "বিক্রেতাকে মেসেজ" : "Message seller"}</button></div></article>)}</div>
          {filtered.length === 0 && <div className="empty-state"><Search size={28} /><b>{bn ? (liveProducts?.length === 0 && !query && category === "All" ? "এখনো কোনো পণ্য প্রকাশিত হয়নি" : "কোনো পণ্য পাওয়া যায়নি") : (liveProducts?.length === 0 && !query && category === "All" ? "No products have been published yet" : "No products found")}</b><span>{bn ? (liveProducts?.length === 0 && !query && category === "All" ? "MAVO-তে প্রথম পণ্য প্রকাশ করতে বিক্রেতা হিসেবে যোগ দিন।" : "অন্য শব্দ দিয়ে খুঁজে দেখুন।") : (liveProducts?.length === 0 && !query && category === "All" ? "Join as a seller to publish the first product on MAVO." : "Try another search term.")}</span></div>}
          <div className="demo-note">{!supabase ? (bn ? "ডেমো পণ্য দেখানো হচ্ছে। Supabase যুক্ত হলে বাস্তব পণ্য দেখাবে।" : "Showing demo products. Configure Supabase to load live listings.") : liveProducts === null ? (bn ? "সার্ভার থেকে পণ্য লোড হচ্ছে..." : "Loading products from MAVO server...") : (bn ? "MAVO সার্ভার থেকে প্রকাশিত পণ্য দেখানো হচ্ছে।" : "Showing published products from the MAVO backend.")}</div>
        </section>

        <section className="seller-cta"><div><span className="eyebrow">SELL ON MAVO</span><h2>{bn ? "আপনার পণ্য, আপনার স্টোর।" : "Your products. Your store."}</h2><p>{bn ? "MAVO-তে নিজের স্টোর তৈরি করে সারা বাংলাদেশের ক্রেতাদের কাছে পৌঁছান।" : "Open your store on MAVO and reach customers across Bangladesh."}</p></div><button className="primary-btn" onClick={startSellerApplication}>{bn ? "বিক্রি শুরু করুন" : "Start selling"} <ArrowRight size={17} /></button></section>
      </main>

      {sellerPaymentOpen && <div role="dialog" aria-modal="true" style={{ position: "fixed", inset: 0, zIndex: 1050, background: "rgba(4, 12, 24, .72)", display: "grid", placeItems: "center", padding: 18 }}>
        <form onSubmit={submitSellerPaymentReference} style={{ width: "min(100%, 440px)", background: "#fff", color: "#172033", borderRadius: 18, padding: 22, display: "grid", gap: 12 }}>
          <h2>{bn ? "বিক্রেতা যাচাইকরণ — ৳৯৯" : "Seller verification — ৳99"}</h2>
          <p>{bn ? <>আবেদন সংরক্ষিত হয়েছে। নির্বাচিত মাধ্যমে নিচের নম্বরে ৳৯৯ পাঠান। নম্বরটি MAVO-এর প্রকাশ্য পেমেন্ট নম্বর।</> : <>Application saved. Send ৳99 to the number shown below using the selected payment method. This is MAVO’s public payment number.</>}</p>
          <label>{bn ? "পেমেন্ট মাধ্যম" : "Payment method"} <select value={sellerPaymentProvider} onChange={e => setSellerPaymentProvider(e.target.value as "bkash" | "nagad")}><option value="bkash">bKash</option><option value="nagad">Nagad</option></select><div style={{ marginTop: 8, padding: 12, borderRadius: 10, background: "#f1f6ff", display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8 }}><strong style={{ fontSize: 18, letterSpacing: 1 }}>{sellerPaymentNumbers[sellerPaymentProvider as "bkash" | "nagad"]}</strong><button type="button" onClick={() => { void navigator.clipboard?.writeText(sellerPaymentNumbers[sellerPaymentProvider as "bkash" | "nagad"]); announce(bn ? "পেমেন্ট নম্বর কপি হয়েছে।" : "Payment number copied."); }}>{bn ? "কপি" : "Copy"}</button></div></label>
          <label>Transaction ID <input required minLength={6} maxLength={80} value={sellerTransactionId} onChange={e => setSellerTransactionId(e.target.value)} /></label>
          <p>{bn ? "টাকা পাঠানোর পর Transaction ID লিখে জমা দিন। অ্যাডমিন পেমেন্ট যাচাই করবেন।" : "After sending the payment, enter the transaction ID. An admin will verify it."}</p>
          <button type="submit" disabled={sellerPaymentSubmitting || !sellerPaymentNumbers[sellerPaymentProvider]?.trim()}>{sellerPaymentSubmitting ? "Submitting..." : (bn ? "Transaction ID জমা দিন" : "Submit transaction ID")}</button>
          <button type="button" onClick={() => setSellerPaymentOpen(false)}>{bn ? "পরে করব" : "Do this later"}</button>
        </form>
      </div>}
      {sellerReviewNoticeOpen && <div role="dialog" aria-modal="true" aria-labelledby="seller-review-title" style={{ position: "fixed", inset: 0, zIndex: 1150, background: "rgba(4, 12, 24, .76)", display: "grid", placeItems: "center", padding: 18 }}>
        <section style={{ width: "min(100%, 440px)", background: "#fff", color: "#172033", borderRadius: 20, padding: 26, boxShadow: "0 20px 70px rgba(0,0,0,.3)", display: "grid", gap: 14, textAlign: "center" }}>
          <div style={{ width: 62, height: 62, borderRadius: "50%", margin: "0 auto", display: "grid", placeItems: "center", background: "#e8f7ee", color: "#16834a" }}><Check size={32} /></div>
          <h2 id="seller-review-title" style={{ margin: 0, fontSize: 22 }}>{bn ? "আপনার আবেদন সম্পূর্ণ হয়েছে!" : "Your application is complete!"}</h2>
          <p style={{ margin: 0, color: "#475467", lineHeight: 1.7 }}>{bn ? "আপনার বিক্রেতা হওয়ার আবেদন এবং পেমেন্ট রেফারেন্স সফলভাবে জমা হয়েছে। এখন MAVO অ্যাডমিন আপনার দেওয়া তথ্য ও পেমেন্ট যাচাই করছেন। অনুগ্রহ করে অপেক্ষা করুন।" : "Your seller application and payment reference have been submitted successfully. MAVO admins are now reviewing your information and payment. Please wait."}</p>
          <div style={{ background: "#fff7e8", color: "#8a5b16", borderRadius: 12, padding: 13, fontSize: 13, lineHeight: 1.6, textAlign: "left" }}>{bn ? "মনে রাখবেন: যাচাই শেষ না হওয়া পর্যন্ত আপনার বিক্রেতা অ্যাকাউন্ট চালু হবে না। অনুমোদন হলে আপনি MAVO-তে বিক্রি শুরু করতে পারবেন।" : "Please note: your seller account will not be activated until the review is complete. You can start selling on MAVO after approval."}</div>
          <div style={{ display: "flex", alignItems: "center", justifyContent: "center", gap: 8, color: "#16834a", fontWeight: 700, fontSize: 13 }}><span style={{ width: 9, height: 9, borderRadius: "50%", background: "#16a34a" }} />{bn ? "অ্যাডমিনের যাচাইয়ের অপেক্ষায়" : "Awaiting admin review"}</div>
          <button type="button" onClick={() => setSellerReviewNoticeOpen(false)} style={{ border: 0, borderRadius: 11, padding: 13, background: "#1677ff", color: "#fff", fontWeight: 700, cursor: "pointer" }}>{bn ? "ঠিক আছে" : "Got it"}</button>
        </section>
      </div>}
      {inboxOpen && <div role="dialog" aria-modal="true" aria-label={bn ? "ইনবক্স" : "Inbox"} onClick={() => setInboxOpen(false)} style={{ position: "fixed", inset: 0, zIndex: 1120, background: "rgba(4, 12, 24, .76)", display: "grid", placeItems: "center", padding: 12 }}>
        <section onClick={event => event.stopPropagation()} style={{ width: "min(100%, 900px)", height: "min(82vh, 720px)", background: "#fff", color: "#172033", borderRadius: 18, padding: 16, display: "flex", flexDirection: "column", gap: 12, boxShadow: "0 20px 70px rgba(0,0,0,.3)" }}>
          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 10 }}>
            <div><h2 style={{ margin: 0 }}>{bn ? "MAVO ইনবক্স" : "MAVO Inbox"}</h2><p style={{ margin: "4px 0 0", color: "#64748b", fontSize: 12 }}>{bn ? "ক্রেতা ও বিক্রেতার কথোপকথন" : "Buyer and seller conversations"}</p></div>
            <div style={{ display: "flex", gap: 8 }}><button type="button" onClick={() => { void loadConversations(); if (activeConversationId) void loadMessages(activeConversationId); }} style={{ border: "1px solid #dbe3ee", borderRadius: 9, padding: "8px 10px", background: "#fff" }}>{bn ? "রিফ্রেশ" : "Refresh"}</button><button type="button" onClick={() => setInboxOpen(false)} aria-label="Close" style={{ border: 0, background: "transparent", fontSize: 25, color: "#64748b" }}>×</button></div>
          </div>
          {!account ? <p style={{ color: "#64748b" }}>{bn ? "ইনবক্স দেখতে Google দিয়ে লগইন করুন।" : "Sign in with Google to view your inbox."}</p> : <div style={{ display: "grid", gridTemplateColumns: "minmax(125px, 0.8fr) minmax(0, 1.7fr)", gap: 12, minHeight: 0, flex: 1 }}>
            <div style={{ overflowY: "auto", border: "1px solid #e7edf5", borderRadius: 12, padding: 6 }}>
              {inboxLoading && <p style={{ padding: 8, color: "#64748b", fontSize: 12 }}>{bn ? "লোড হচ্ছে..." : "Loading..."}</p>}
              {!inboxLoading && conversations.length === 0 && <p style={{ padding: 8, color: "#64748b", fontSize: 12 }}>{bn ? "এখনো কোনো কথোপকথন নেই। কোনো পণ্যের পাশে মেসেজ বাটনে চাপ দিন।" : "No conversations yet. Use Message seller on a live product."}</p>}
              {conversations.map(row => <button key={row.id} type="button" onClick={() => { setActiveConversationId(row.id); void loadMessages(row.id); }} style={{ display: "block", width: "100%", textAlign: "left", border: 0, borderRadius: 9, padding: 10, marginBottom: 4, background: activeConversationId === row.id ? "#eaf3ff" : "#fff", color: "#172033", overflowWrap: "anywhere" }}>
                <strong style={{ display: "block", fontSize: 12 }}>{row.buyer_id === account.id ? (bn ? "বিক্রেতার সঙ্গে" : "With seller") : (bn ? "ক্রেতার সঙ্গে" : "With buyer")}</strong>
                <small style={{ color: "#64748b" }}>{row.product_id ? row.product_id.slice(0, 8) : (bn ? "সাধারণ কথোপকথন" : "General conversation")}</small>
              </button>)}
            </div>
            <div style={{ minWidth: 0, display: "flex", flexDirection: "column", border: "1px solid #e7edf5", borderRadius: 12, padding: 10 }}>
              <div style={{ flex: 1, minHeight: 0, overflowY: "auto", display: "flex", flexDirection: "column", gap: 8, padding: 4 }}>
                {!activeConversationId && <p style={{ color: "#64748b", fontSize: 12 }}>{bn ? "একটি কথোপকথন নির্বাচন করুন।" : "Select a conversation."}</p>}
                {messages.map(message => <div key={message.id} style={{ alignSelf: message.sender_id === account.id ? "flex-end" : "flex-start", maxWidth: "88%", background: message.sender_id === account.id ? "#eaf3ff" : "#f1f4f8", borderRadius: 12, padding: "9px 11px", overflowWrap: "anywhere" }}>
                  <p style={{ margin: 0, fontSize: 13, whiteSpace: "pre-wrap" }}>{message.body}</p><small style={{ color: "#64748b", fontSize: 9 }}>{new Date(message.created_at).toLocaleString(bn ? "bn-BD" : "en-BD")}</small>
                </div>)}
              </div>
              <div style={{ display: "flex", gap: 7, marginTop: 9 }}>
                <input value={chatDraft} onChange={e => setChatDraft(e.target.value)} onKeyDown={e => { if (e.key === "Enter" && !e.shiftKey) { e.preventDefault(); void sendChatMessage(); } }} placeholder={bn ? "মেসেজ লিখুন..." : "Write a message..."} disabled={!activeConversationId || messageSending} style={{ flex: 1, minWidth: 0, border: "1px solid #dbe3ee", borderRadius: 9, padding: 10 }} />
                <button type="button" onClick={() => { void sendChatMessage(); }} disabled={!activeConversationId || !chatDraft.trim() || messageSending} style={{ border: 0, borderRadius: 9, padding: "0 14px", background: "#1677ff", color: "#fff", opacity: !activeConversationId || !chatDraft.trim() || messageSending ? .5 : 1 }}>{bn ? "পাঠান" : "Send"}</button>
              </div>
            </div>
          </div>}
        </section>
      </div>}
      {profileOpen && <div role="dialog" aria-modal="true" aria-label={bn ? "আপনার প্রোফাইল" : "Your profile"} onClick={() => setProfileOpen(false)} style={{ position: "fixed", inset: 0, zIndex: 1100, background: "rgba(4, 12, 24, .72)", display: "grid", placeItems: "center", padding: 18 }}>
        <section onClick={event => event.stopPropagation()} style={{ width: "min(100%, 420px)", background: "#fff", color: "#172033", borderRadius: 20, padding: 24, boxShadow: "0 20px 70px rgba(0,0,0,.28)", display: "grid", gap: 16, textAlign: "center", position: "relative" }}>
          <button type="button" onClick={() => setProfileOpen(false)} aria-label="Close" style={{ position: "absolute", right: 14, top: 12, border: 0, background: "transparent", color: "#64748b", fontSize: 26, cursor: "pointer" }}>×</button>
          <div style={{ display: "grid", justifyItems: "center", gap: 10, paddingTop: 8 }}>
            {account?.avatar ? <img src={account.avatar} alt="" referrerPolicy="no-referrer" style={{ width: 76, height: 76, borderRadius: "50%", objectFit: "cover", border: "3px solid #e5efff" }} /> : <div style={{ width: 76, height: 76, borderRadius: "50%", display: "grid", placeItems: "center", background: "#e8f1ff", color: "#1677ff" }}><UserRound size={34} /></div>}
            <div><h2 style={{ margin: 0, fontSize: 22 }}>{bn ? "আমার প্রোফাইল" : "My profile"}</h2><p style={{ margin: "5px 0 0", color: "#64748b", fontSize: 13 }}>{bn ? "আপনার MAVO অ্যাকাউন্টের তথ্য" : "Your MAVO account details"}</p></div>
          </div>
          {account ? <div style={{ display: "grid", gap: 10, textAlign: "left", background: "#f5f8fc", borderRadius: 12, padding: 14 }}>
            <div><small style={{ color: "#64748b" }}>{bn ? "নাম" : "Name"}</small><div style={{ fontWeight: 650, overflowWrap: "anywhere" }}>{account.name || (bn ? "নাম দেওয়া নেই" : "Name not provided")}</div></div>
            <div><small style={{ color: "#64748b" }}>Gmail</small><div style={{ fontWeight: 650, overflowWrap: "anywhere" }}>{account.email || (bn ? "ইমেইল পাওয়া যায়নি" : "Email unavailable")}</div></div>
            <div><small style={{ color: "#64748b" }}>{bn ? "অ্যাকাউন্ট" : "Account"}</small><div style={{ fontWeight: 650 }}>{bn ? "Google দিয়ে সংযুক্ত" : "Connected with Google"}</div></div>
          </div> : <p style={{ margin: 0, color: "#64748b" }}>{bn ? "আপনার অ্যাকাউন্ট দেখতে Google দিয়ে লগইন করুন।" : "Sign in with Google to view your account."}</p>}
          {account ? <button onClick={signIn} style={{ border: 0, borderRadius: 11, padding: 13, background: "#e8f1ff", color: "#145fc4", fontWeight: 700, cursor: "pointer" }}>{bn ? "লগআউট করুন" : "Sign out"}</button> : <button onClick={() => { setProfileOpen(false); void signIn(); }} style={{ border: 0, borderRadius: 11, padding: 13, background: "#1677ff", color: "#fff", fontWeight: 700, cursor: "pointer" }}>{bn ? "Google দিয়ে লগইন" : "Sign in with Google"}</button>}
        </section>
      </div>}

      {sellerFormOpen && <div role="dialog" aria-modal="true" aria-label={bn ? "বিক্রেতা আবেদন" : "Seller application"} style={{ position: "fixed", inset: 0, zIndex: 1000, background: "rgba(4, 12, 24, .72)", display: "grid", placeItems: "center", padding: 18 }}>
        <form noValidate onSubmit={(event) => { event.preventDefault(); void submitSellerApplication(); }} style={{ width: "min(100%, 520px)", maxHeight: "88vh", overflowY: "auto", background: "#fff", color: "#172033", borderRadius: 18, padding: 22, boxShadow: "0 20px 70px rgba(0,0,0,.28)", display: "grid", gap: 12 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h2 style={{ margin: 0, fontSize: 21 }}>{bn ? "MAVO বিক্রেতা আবেদন" : "MAVO seller application"}</h2>
            <button type="button" onClick={() => setSellerFormOpen(false)} aria-label="Close" style={{ border: 0, background: "transparent", fontSize: 24, cursor: "pointer" }}>×</button>
          </div>
          <p style={{ margin: 0, color: "#586174", fontSize: 13 }}>{bn ? "যাচাইয়ের জন্য দোকান, মালিক, পণ্য ও ডেলিভারি সম্পর্কে বিস্তারিত দিন।" : "Provide owner, business, product and delivery details for review."}</p>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "মালিক/দায়িত্বশীল ব্যক্তির পূর্ণ নাম" : "Owner full name"}
            <input required maxLength={100} value={sellerOwnerName} onChange={e => setSellerOwnerName(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "দোকানের নাম" : "Store name"}
            <input required maxLength={80} value={sellerBusinessName} onChange={e => setSellerBusinessName(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "মোবাইল নম্বর" : "Phone number"}
            <input required type="tel" maxLength={20} value={sellerPhone} onChange={e => setSellerPhone(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "ব্যবসার ধরন" : "Business type"}
            <select required value={sellerBusinessType} onChange={e => setSellerBusinessType(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="">{bn ? "ব্যবসার ধরন নির্বাচন করুন" : "Select business type"}</option><option value="individual">{bn ? "ব্যক্তিগত বিক্রেতা" : "Individual seller"}</option><option value="registered">{bn ? "নিবন্ধিত ব্যবসা" : "Registered business"}</option><option value="online">{bn ? "অনলাইন দোকান" : "Online store"}</option><option value="local">{bn ? "স্থানীয় দোকান/কারখানা" : "Local shop / maker"}</option></select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "কোন ধরনের পণ্য বিক্রি করবেন?" : "Product categories"}
            <select required value={sellerCategories} onChange={e => setSellerCategories(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="">{bn ? "ক্যাটাগরি নির্বাচন করুন" : "Select a category"}</option>{[["পোশাক ও ফ্যাশন","Clothing & fashion"],["ইলেকট্রনিক্স","Electronics"],["মোবাইল ও অ্যাক্সেসরিজ","Mobile & accessories"],["খাবার ও কৃষিপণ্য","Food & agriculture"],["হস্তশিল্প","Handicrafts"],["ঘর ও আসবাব","Home & furniture"],["সৌন্দর্য ও ব্যক্তিগত যত্ন","Beauty & personal care"],["স্বাস্থ্যসামগ্রী","Health products"],["বই ও স্টেশনারি","Books & stationery"],["শিশু ও খেলনা","Baby & toys"],["গয়না ও অ্যাক্সেসরিজ","Jewellery & accessories"],["অন্যান্য","Other"]].map(([bnLabel,enLabel]) => <option key={bnLabel} value={bnLabel}>{bn ? bnLabel : enLabel}</option>)}</select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "ব্যবসা/পণ্যের বিবরণ" : "Business / product description"}
            <textarea required maxLength={1000} rows={3} value={sellerDescription} onChange={e => setSellerDescription(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "দোকানের ঠিকানা" : "Store address"}
            <input required maxLength={250} value={sellerAddress} onChange={e => setSellerAddress(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "উপজেলা/থানা" : "Upazila / Thana"}
            <select required value={sellerUpazila} onChange={e => setSellerUpazila(e.target.value)} disabled={!sellerDistrict} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9, background: sellerDistrict ? "#fff" : "#f1f3f6" }}><option value="">{bn ? "আগে জেলা নির্বাচন করুন" : "Select district first"}</option>{(selectedLocationDistrict?.upazilas ?? []).map(item => <option key={item.bn} value={item.bn}>{bn ? item.bn : item.en}</option>)}</select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "জেলা" : "District"}
            <select required value={sellerDistrict} onChange={e => { setSellerDistrict(e.target.value); setSellerUpazila(""); }} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="">{bn ? "জেলা নির্বাচন করুন" : "Select district"}</option>{locationDistricts.map(item => <option key={item.id} value={item.bn}>{bn ? item.bn : item.en}</option>)}</select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "ট্রেড লাইসেন্সের অবস্থা" : "Trade licence status"}
            <select required value={sellerTradeLicense} onChange={e => setSellerTradeLicense(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="not_required">{bn ? "প্রযোজ্য নয়" : "Not applicable"}</option><option value="yes">{bn ? "আছে" : "Available"}</option><option value="applied">{bn ? "আবেদন করেছি" : "Applied"}</option><option value="no">{bn ? "নেই" : "Not available"}</option></select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "ফেসবুক পেজ/ওয়েবসাইট লিংক (ঐচ্ছিক)" : "Facebook / website link (optional)"}
            <input type="url" maxLength={300} value={sellerOnlineUrl} onChange={e => setSellerOnlineUrl(e.target.value)} placeholder="https://" style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "অর্ডার কীভাবে পাঠাবেন?" : "Order fulfillment"}
            <select required value={sellerFulfillment} onChange={e => setSellerFulfillment(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="self">{bn ? "নিজে" : "Self delivery"}</option><option value="courier">{bn ? "কুরিয়ার" : "Courier"}</option><option value="both">{bn ? "দুটিই" : "Both"}</option></select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "মাসে আনুমানিক অর্ডার সামলানোর ক্ষমতা" : "Monthly order capacity"}
            <select required value={sellerExpectedOrders} onChange={e => setSellerExpectedOrders(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }}><option value="1-10">1–10</option><option value="11-50">11–50</option><option value="51-100">51–100</option><option value="100+">100+</option></select>
          </label>
          <label style={{ display: "grid", gap: 5, fontSize: 13 }}>{bn ? "রিটার্ন/সমস্যা হলে কীভাবে সমাধান করবেন?" : "Return / issue handling"}
            <textarea required maxLength={1000} rows={3} value={sellerReturnPolicy} onChange={e => setSellerReturnPolicy(e.target.value)} style={{ padding: 12, border: "1px solid #cbd3df", borderRadius: 9 }} />
          </label>
          <label style={{ display: "flex", gap: 9, alignItems: "flex-start", fontSize: 13 }}><input required type="checkbox" checked={sellerAgreement} onChange={e => setSellerAgreement(e.target.checked)} />{bn ? "আমি সঠিক তথ্য দিয়েছি এবং MAVO-এর বিক্রেতা নীতিমালা মেনে চলব।" : "I confirm these details are accurate and agree to follow MAVO seller rules."}</label>
          <p style={{ margin: 0, color: "#8a5b16", fontSize: 12 }}>{bn ? "আবেদন জমা হলে পরের ধাপে bKash/Nagad-এ ৳৯৯ পাঠিয়ে Transaction ID জমা দিতে হবে। অ্যাডমিন পেমেন্ট যাচাই করবেন।" : "After submitting, you will be asked to pay ৳99 via bKash/Nagad and submit the transaction ID. An admin will verify the payment."}</p>
          {sellerFormError && <p role="alert" style={{ margin: 0, padding: 11, borderRadius: 9, background: "#fff1f0", color: "#b42318", fontSize: 13, fontWeight: 600 }}>{sellerFormError}</p>}
          <button type="button" disabled={sellerSubmitting} onClick={() => { void submitSellerApplication(); }} style={{ border: 0, borderRadius: 10, padding: 13, background: "#1677ff", color: "#fff", fontWeight: 700, cursor: sellerSubmitting ? "wait" : "pointer", opacity: sellerSubmitting ? .7 : 1 }}>{sellerSubmitting ? (bn ? "জমা হচ্ছে..." : "Submitting...") : (bn ? "আবেদন জমা দিন" : "Submit application")}</button>
        </form>
      </div>}
      <footer><a className="brand footer-brand" href="#"><span className="brand-mark">M</span><span>MAVO<small>MADE FOR BANGLADESH.</small></span></a><span>© 2026 MAVO. {bn ? "বাংলাদেশের জন্য তৈরি।" : "Made for Bangladesh."}</span><span>{bn ? "প্রাথমিক সংস্করণ · ০.১.০" : "Foundation release · 0.1.0"}</span></footer>

      <nav className="bottom-nav"><button className={activeTab === "Home" ? "active" : ""} onClick={() => { setActiveTab("Home"); window.scrollTo({ top: 0, behavior: "smooth" }); }}><Home size={19} /><span>{bn ? "হোম" : "Home"}</span></button><button className={activeTab === "Explore" ? "active" : ""} onClick={() => { setActiveTab("Explore"); document.getElementById("discover")?.scrollIntoView({ behavior: "smooth" }); }}><Compass size={19} /><span>{bn ? "এক্সপ্লোর" : "Explore"}</span></button><button className="sell-nav" onClick={startSellerApplication}><span><Plus size={21} /></span><small>{bn ? "বিক্রি" : "Sell"}</small></button><button onClick={() => { if (!account) { void signIn(); return; } setInboxOpen(true); void loadConversations(); }}><MessageCircle size={19} /><span>{bn ? "ইনবক্স" : "Inbox"}</span></button><button className={profileOpen ? "active" : ""} onClick={() => { setProfileOpen(true); setActiveTab("Profile"); }}><UserRound size={19} /><span>{bn ? "প্রোফাইল" : "Profile"}</span></button></nav>
      {notice && <div className="toast" role="status">{notice}</div>}
    </div>
  );
}