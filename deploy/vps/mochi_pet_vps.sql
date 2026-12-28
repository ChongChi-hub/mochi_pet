--
-- PostgreSQL database dump
--

\restrict HQal5pX33OjP5xDK4VrMtHhuXB0BONfU7VqSh1oKj7dJl5W3ZsE3aXuyWUIM55u

-- Dumped from database version 16.16 (Debian 16.16-1.pgdg12+1)
-- Dumped by pg_dump version 16.16 (Debian 16.16-1.pgdg12+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.support_tickets DROP CONSTRAINT IF EXISTS support_tickets_customer_id_fkey;
ALTER TABLE IF EXISTS ONLY public.support_messages DROP CONSTRAINT IF EXISTS support_messages_ticket_id_fkey;
ALTER TABLE IF EXISTS ONLY public.support_messages DROP CONSTRAINT IF EXISTS support_messages_sender_id_fkey;
ALTER TABLE IF EXISTS ONLY public.staff_shifts DROP CONSTRAINT IF EXISTS staff_shifts_staff_id_fkey;
ALTER TABLE IF EXISTS ONLY public.site_settings DROP CONSTRAINT IF EXISTS site_settings_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.service_price_rules DROP CONSTRAINT IF EXISTS service_price_rules_service_id_fkey;
ALTER TABLE IF EXISTS ONLY public.reminders DROP CONSTRAINT IF EXISTS reminders_vaccination_id_fkey;
ALTER TABLE IF EXISTS ONLY public.reminders DROP CONSTRAINT IF EXISTS reminders_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.reminders DROP CONSTRAINT IF EXISTS reminders_pet_id_fkey;
ALTER TABLE IF EXISTS ONLY public.refresh_tokens DROP CONSTRAINT IF EXISTS refresh_tokens_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_category_id_fkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_brand_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_variants DROP CONSTRAINT IF EXISTS product_variants_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_reviews DROP CONSTRAINT IF EXISTS product_reviews_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_reviews DROP CONSTRAINT IF EXISTS product_reviews_customer_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_reviews DROP CONSTRAINT IF EXISTS product_reviews_admin_replied_by_fkey;
ALTER TABLE IF EXISTS ONLY public.product_images DROP CONSTRAINT IF EXISTS product_images_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.pets DROP CONSTRAINT IF EXISTS pets_owner_id_fkey;
ALTER TABLE IF EXISTS ONLY public.pet_vaccinations DROP CONSTRAINT IF EXISTS pet_vaccinations_pet_id_fkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_order_id_fkey;
ALTER TABLE IF EXISTS ONLY public.password_reset_tokens DROP CONSTRAINT IF EXISTS password_reset_tokens_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_voucher_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_shipping_voucher_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_shipper_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_created_by_staff_id_fkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_branch_id_fkey;
ALTER TABLE IF EXISTS ONLY public.order_items DROP CONSTRAINT IF EXISTS order_items_variant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.order_items DROP CONSTRAINT IF EXISTS order_items_order_id_fkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.membership_transactions DROP CONSTRAINT IF EXISTS membership_transactions_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.inventory_movements DROP CONSTRAINT IF EXISTS inventory_movements_variant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.inventory_movements DROP CONSTRAINT IF EXISTS inventory_movements_created_by_fkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS fk_payments_booking;
ALTER TABLE IF EXISTS ONLY public.categories DROP CONSTRAINT IF EXISTS categories_parent_id_fkey;
ALTER TABLE IF EXISTS ONLY public.carts DROP CONSTRAINT IF EXISTS carts_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cart_items DROP CONSTRAINT IF EXISTS cart_items_variant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.cart_items DROP CONSTRAINT IF EXISTS cart_items_cart_id_fkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_service_id_fkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_pet_id_fkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_groomer_id_fkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_customer_id_fkey;
ALTER TABLE IF EXISTS ONLY public.booking_progress DROP CONSTRAINT IF EXISTS booking_progress_updated_by_fkey;
ALTER TABLE IF EXISTS ONLY public.booking_progress DROP CONSTRAINT IF EXISTS booking_progress_booking_id_fkey;
ALTER TABLE IF EXISTS ONLY public.addresses DROP CONSTRAINT IF EXISTS addresses_user_id_fkey;
DROP INDEX IF EXISTS public.uq_vouchers_code_upper;
DROP INDEX IF EXISTS public.uq_users_email_lower;
DROP INDEX IF EXISTS public.uq_store_branches_single_hq;
DROP INDEX IF EXISTS public.uq_reminders_active_schedule;
DROP INDEX IF EXISTS public.uq_addresses_default_per_user;
DROP INDEX IF EXISTS public.idx_users_role_status;
DROP INDEX IF EXISTS public.idx_users_customer_phone;
DROP INDEX IF EXISTS public.idx_support_tickets_customer_last;
DROP INDEX IF EXISTS public.idx_support_tickets_admin_queue;
DROP INDEX IF EXISTS public.idx_support_messages_ticket;
DROP INDEX IF EXISTS public.idx_staff_shifts_day_staff;
DROP INDEX IF EXISTS public.idx_service_price_rules_service;
DROP INDEX IF EXISTS public.idx_reminders_vaccination_id;
DROP INDEX IF EXISTS public.idx_reminders_status_remind_at;
DROP INDEX IF EXISTS public.idx_reminders_pet_id;
DROP INDEX IF EXISTS public.idx_registration_otps_email_created;
DROP INDEX IF EXISTS public.idx_refresh_tokens_user_id;
DROP INDEX IF EXISTS public.idx_products_search_fts;
DROP INDEX IF EXISTS public.idx_products_category_status;
DROP INDEX IF EXISTS public.idx_products_brand_active;
DROP INDEX IF EXISTS public.idx_products_allergen_tags;
DROP INDEX IF EXISTS public.idx_product_variants_product_id;
DROP INDEX IF EXISTS public.idx_product_reviews_product_created;
DROP INDEX IF EXISTS public.idx_product_images_product_sort;
DROP INDEX IF EXISTS public.idx_pets_owner_active;
DROP INDEX IF EXISTS public.idx_pets_allergen_tags;
DROP INDEX IF EXISTS public.idx_pet_vaccinations_pet_date;
DROP INDEX IF EXISTS public.idx_payments_paid_status_type;
DROP INDEX IF EXISTS public.idx_payments_order_id;
DROP INDEX IF EXISTS public.idx_payments_booking_id;
DROP INDEX IF EXISTS public.idx_password_reset_user_id;
DROP INDEX IF EXISTS public.idx_outbox_events_unpublished;
DROP INDEX IF EXISTS public.idx_orders_user_created;
DROP INDEX IF EXISTS public.idx_orders_status_created;
DROP INDEX IF EXISTS public.idx_orders_shipper_status_created;
DROP INDEX IF EXISTS public.idx_orders_ready_for_shipping;
DROP INDEX IF EXISTS public.idx_order_items_order_id;
DROP INDEX IF EXISTS public.idx_notifications_user_unread_created;
DROP INDEX IF EXISTS public.idx_membership_tx_user_created;
DROP INDEX IF EXISTS public.idx_inventory_movements_variant_created;
DROP INDEX IF EXISTS public.idx_bookings_status_hold;
DROP INDEX IF EXISTS public.idx_bookings_groomer_start;
DROP INDEX IF EXISTS public.idx_bookings_customer_start;
DROP INDEX IF EXISTS public.idx_booking_progress_booking_created;
DROP INDEX IF EXISTS public.idx_addresses_user_id;
DROP INDEX IF EXISTS public.flyway_schema_history_s_idx;
ALTER TABLE IF EXISTS ONLY public.vouchers DROP CONSTRAINT IF EXISTS vouchers_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_email_key;
ALTER TABLE IF EXISTS ONLY public.support_tickets DROP CONSTRAINT IF EXISTS support_tickets_pkey;
ALTER TABLE IF EXISTS ONLY public.support_tickets DROP CONSTRAINT IF EXISTS support_tickets_code_key;
ALTER TABLE IF EXISTS ONLY public.support_messages DROP CONSTRAINT IF EXISTS support_messages_pkey;
ALTER TABLE IF EXISTS ONLY public.store_branches DROP CONSTRAINT IF EXISTS store_branches_pkey;
ALTER TABLE IF EXISTS ONLY public.staff_shifts DROP CONSTRAINT IF EXISTS staff_shifts_staff_id_day_of_week_key;
ALTER TABLE IF EXISTS ONLY public.staff_shifts DROP CONSTRAINT IF EXISTS staff_shifts_pkey;
ALTER TABLE IF EXISTS ONLY public.site_settings DROP CONSTRAINT IF EXISTS site_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.services DROP CONSTRAINT IF EXISTS services_pkey;
ALTER TABLE IF EXISTS ONLY public.service_price_rules DROP CONSTRAINT IF EXISTS service_price_rules_pkey;
ALTER TABLE IF EXISTS ONLY public.reminders DROP CONSTRAINT IF EXISTS reminders_pkey;
ALTER TABLE IF EXISTS ONLY public.registration_otps DROP CONSTRAINT IF EXISTS registration_otps_pkey;
ALTER TABLE IF EXISTS ONLY public.refresh_tokens DROP CONSTRAINT IF EXISTS refresh_tokens_token_hash_key;
ALTER TABLE IF EXISTS ONLY public.refresh_tokens DROP CONSTRAINT IF EXISTS refresh_tokens_pkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_slug_key;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_pkey;
ALTER TABLE IF EXISTS ONLY public.product_variants DROP CONSTRAINT IF EXISTS product_variants_sku_key;
ALTER TABLE IF EXISTS ONLY public.product_variants DROP CONSTRAINT IF EXISTS product_variants_pkey;
ALTER TABLE IF EXISTS ONLY public.product_reviews DROP CONSTRAINT IF EXISTS product_reviews_product_id_customer_id_key;
ALTER TABLE IF EXISTS ONLY public.product_reviews DROP CONSTRAINT IF EXISTS product_reviews_pkey;
ALTER TABLE IF EXISTS ONLY public.product_images DROP CONSTRAINT IF EXISTS product_images_pkey;
ALTER TABLE IF EXISTS ONLY public.processed_events DROP CONSTRAINT IF EXISTS processed_events_pkey;
ALTER TABLE IF EXISTS ONLY public.pets DROP CONSTRAINT IF EXISTS pets_pkey;
ALTER TABLE IF EXISTS ONLY public.pet_vaccinations DROP CONSTRAINT IF EXISTS pet_vaccinations_pkey;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_txn_ref_key;
ALTER TABLE IF EXISTS ONLY public.payments DROP CONSTRAINT IF EXISTS payments_pkey;
ALTER TABLE IF EXISTS ONLY public.password_reset_tokens DROP CONSTRAINT IF EXISTS password_reset_tokens_token_hash_key;
ALTER TABLE IF EXISTS ONLY public.password_reset_tokens DROP CONSTRAINT IF EXISTS password_reset_tokens_pkey;
ALTER TABLE IF EXISTS ONLY public.outbox_events DROP CONSTRAINT IF EXISTS outbox_events_pkey;
ALTER TABLE IF EXISTS ONLY public.outbox_events DROP CONSTRAINT IF EXISTS outbox_events_event_id_key;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_pkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_code_key;
ALTER TABLE IF EXISTS ONLY public.order_items DROP CONSTRAINT IF EXISTS order_items_pkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_pkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS no_overlap_per_groomer;
ALTER TABLE IF EXISTS ONLY public.membership_transactions DROP CONSTRAINT IF EXISTS membership_transactions_source_type_source_id_key;
ALTER TABLE IF EXISTS ONLY public.membership_transactions DROP CONSTRAINT IF EXISTS membership_transactions_pkey;
ALTER TABLE IF EXISTS ONLY public.inventory_movements DROP CONSTRAINT IF EXISTS inventory_movements_pkey;
ALTER TABLE IF EXISTS ONLY public.flyway_schema_history DROP CONSTRAINT IF EXISTS flyway_schema_history_pk;
ALTER TABLE IF EXISTS ONLY public.categories DROP CONSTRAINT IF EXISTS categories_slug_key;
ALTER TABLE IF EXISTS ONLY public.categories DROP CONSTRAINT IF EXISTS categories_pkey;
ALTER TABLE IF EXISTS ONLY public.carts DROP CONSTRAINT IF EXISTS carts_user_id_key;
ALTER TABLE IF EXISTS ONLY public.carts DROP CONSTRAINT IF EXISTS carts_pkey;
ALTER TABLE IF EXISTS ONLY public.cart_items DROP CONSTRAINT IF EXISTS cart_items_pkey;
ALTER TABLE IF EXISTS ONLY public.cart_items DROP CONSTRAINT IF EXISTS cart_items_cart_id_variant_id_key;
ALTER TABLE IF EXISTS ONLY public.brands DROP CONSTRAINT IF EXISTS brands_pkey;
ALTER TABLE IF EXISTS ONLY public.brands DROP CONSTRAINT IF EXISTS brands_name_key;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_pkey;
ALTER TABLE IF EXISTS ONLY public.bookings DROP CONSTRAINT IF EXISTS bookings_code_key;
ALTER TABLE IF EXISTS ONLY public.booking_progress DROP CONSTRAINT IF EXISTS booking_progress_pkey;
ALTER TABLE IF EXISTS ONLY public.addresses DROP CONSTRAINT IF EXISTS addresses_pkey;
ALTER TABLE IF EXISTS public.product_reviews ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.outbox_events ALTER COLUMN id DROP DEFAULT;
DROP TABLE IF EXISTS public.vouchers;
DROP TABLE IF EXISTS public.users;
DROP TABLE IF EXISTS public.support_tickets;
DROP TABLE IF EXISTS public.support_messages;
DROP TABLE IF EXISTS public.store_branches;
DROP TABLE IF EXISTS public.staff_shifts;
DROP TABLE IF EXISTS public.site_settings;
DROP TABLE IF EXISTS public.services;
DROP TABLE IF EXISTS public.service_price_rules;
DROP TABLE IF EXISTS public.reminders;
DROP TABLE IF EXISTS public.registration_otps;
DROP TABLE IF EXISTS public.refresh_tokens;
DROP TABLE IF EXISTS public.products;
DROP TABLE IF EXISTS public.product_variants;
DROP SEQUENCE IF EXISTS public.product_reviews_id_seq;
DROP TABLE IF EXISTS public.product_reviews;
DROP TABLE IF EXISTS public.product_images;
DROP TABLE IF EXISTS public.processed_events;
DROP TABLE IF EXISTS public.pets;
DROP TABLE IF EXISTS public.pet_vaccinations;
DROP TABLE IF EXISTS public.payments;
DROP TABLE IF EXISTS public.password_reset_tokens;
DROP SEQUENCE IF EXISTS public.outbox_events_id_seq;
DROP TABLE IF EXISTS public.outbox_events;
DROP TABLE IF EXISTS public.orders;
DROP TABLE IF EXISTS public.order_items;
DROP TABLE IF EXISTS public.notifications;
DROP TABLE IF EXISTS public.membership_transactions;
DROP TABLE IF EXISTS public.inventory_movements;
DROP TABLE IF EXISTS public.flyway_schema_history;
DROP TABLE IF EXISTS public.categories;
DROP TABLE IF EXISTS public.carts;
DROP TABLE IF EXISTS public.cart_items;
DROP TABLE IF EXISTS public.brands;
DROP TABLE IF EXISTS public.bookings;
DROP TABLE IF EXISTS public.booking_progress;
DROP TABLE IF EXISTS public.addresses;
DROP EXTENSION IF EXISTS vector;
DROP EXTENSION IF EXISTS btree_gist;
--
-- Name: btree_gist; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA public;


--
-- Name: EXTENSION btree_gist; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION btree_gist IS 'support for indexing common datatypes in GiST';


--
-- Name: vector; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;


--
-- Name: EXTENSION vector; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION vector IS 'vector data type and ivfflat and hnsw access methods';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: addresses; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.addresses (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    receiver_name character varying(150) NOT NULL,
    phone character varying(30) NOT NULL,
    province character varying(100) NOT NULL,
    district character varying(100) NOT NULL,
    ward character varying(100) NOT NULL,
    street character varying(255) NOT NULL,
    is_default boolean DEFAULT false NOT NULL,
    latitude double precision,
    longitude double precision
);


--
-- Name: addresses_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.addresses ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.addresses_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: booking_progress; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.booking_progress (
    id bigint NOT NULL,
    booking_id bigint NOT NULL,
    step character varying(30) NOT NULL,
    note text,
    media_url text,
    updated_by bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT booking_progress_step_check CHECK (((step)::text = ANY ((ARRAY['CHECKED_IN'::character varying, 'BATHING'::character varying, 'DRYING'::character varying, 'TRIMMING'::character varying, 'DONE'::character varying])::text[])))
);


--
-- Name: booking_progress_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.booking_progress ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.booking_progress_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: bookings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.bookings (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    customer_id bigint NOT NULL,
    pet_id bigint NOT NULL,
    service_id bigint NOT NULL,
    groomer_id bigint NOT NULL,
    start_time timestamp with time zone NOT NULL,
    end_time timestamp with time zone NOT NULL,
    status character varying(30) NOT NULL,
    total_amount bigint NOT NULL,
    deposit_amount bigint NOT NULL,
    hold_expires_at timestamp with time zone NOT NULL,
    note text,
    version integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    original_amount bigint,
    member_discount bigint DEFAULT 0 NOT NULL,
    member_tier character varying(20),
    customer_name character varying(150),
    customer_phone character varying(30),
    pet_name character varying(120),
    pet_species character varying(20),
    pet_weight_kg numeric(5,2),
    groomer_name character varying(150),
    groomer_email character varying(255),
    CONSTRAINT bookings_check CHECK ((end_time > start_time)),
    CONSTRAINT bookings_check1 CHECK (((deposit_amount >= 0) AND (deposit_amount <= total_amount))),
    CONSTRAINT bookings_member_discount_check CHECK ((member_discount >= 0)),
    CONSTRAINT bookings_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING_DEPOSIT'::character varying, 'CONFIRMED'::character varying, 'CHECKED_IN'::character varying, 'IN_PROGRESS'::character varying, 'COMPLETED'::character varying, 'CANCELLED'::character varying, 'EXPIRED'::character varying, 'NO_SHOW'::character varying])::text[]))),
    CONSTRAINT bookings_total_amount_check CHECK ((total_amount >= 0))
);


--
-- Name: bookings_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.bookings ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.bookings_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: brands; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.brands (
    id bigint NOT NULL,
    name character varying(120) NOT NULL,
    logo_url text,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: brands_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.brands ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.brands_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: cart_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cart_items (
    id bigint NOT NULL,
    cart_id bigint NOT NULL,
    variant_id bigint NOT NULL,
    quantity integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT cart_items_quantity_check CHECK ((quantity > 0))
);


--
-- Name: cart_items_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.cart_items ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.cart_items_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: carts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.carts (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: carts_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.carts ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.carts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: categories; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.categories (
    id bigint NOT NULL,
    parent_id bigint,
    name character varying(120) NOT NULL,
    slug character varying(150) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: categories_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.categories ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.categories_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: inventory_movements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.inventory_movements (
    id bigint NOT NULL,
    variant_id bigint NOT NULL,
    delta integer NOT NULL,
    reason character varying(20) NOT NULL,
    ref_id bigint,
    note text,
    created_by bigint,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT inventory_movements_delta_check CHECK ((delta <> 0)),
    CONSTRAINT inventory_movements_reason_check CHECK (((reason)::text = ANY ((ARRAY['ORDER'::character varying, 'CANCEL'::character varying, 'IMPORT'::character varying, 'ADJUST'::character varying])::text[])))
);


--
-- Name: inventory_movements_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.inventory_movements ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.inventory_movements_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: membership_transactions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.membership_transactions (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    source_type character varying(30) NOT NULL,
    source_id bigint NOT NULL,
    source_code character varying(40) NOT NULL,
    amount bigint NOT NULL,
    tier_before character varying(20) NOT NULL,
    tier_after character varying(20) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT membership_transactions_amount_check CHECK ((amount > 0)),
    CONSTRAINT membership_transactions_source_type_check CHECK (((source_type)::text = ANY ((ARRAY['ORDER_ONLINE'::character varying, 'ORDER_POS'::character varying, 'SPA_BOOKING'::character varying])::text[])))
);


--
-- Name: membership_transactions_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.membership_transactions ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.membership_transactions_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notifications (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    type character varying(20) NOT NULL,
    title character varying(200) NOT NULL,
    content text NOT NULL,
    link character varying(255),
    is_read boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT notifications_type_check CHECK (((type)::text = ANY ((ARRAY['ORDER'::character varying, 'BOOKING'::character varying, 'PROGRESS'::character varying, 'REMINDER'::character varying])::text[])))
);


--
-- Name: notifications_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.notifications ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.notifications_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: order_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_items (
    id bigint NOT NULL,
    order_id bigint NOT NULL,
    variant_id bigint NOT NULL,
    product_name character varying(200) NOT NULL,
    variant_name character varying(120) NOT NULL,
    sku character varying(80) NOT NULL,
    unit_price bigint NOT NULL,
    quantity integer NOT NULL,
    CONSTRAINT order_items_quantity_check CHECK ((quantity > 0)),
    CONSTRAINT order_items_unit_price_check CHECK ((unit_price >= 0))
);


--
-- Name: order_items_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.order_items ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.order_items_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: orders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.orders (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    user_id bigint NOT NULL,
    status character varying(30) NOT NULL,
    subtotal bigint NOT NULL,
    shipping_fee bigint NOT NULL,
    discount bigint DEFAULT 0 NOT NULL,
    total bigint NOT NULL,
    receiver_name character varying(150) NOT NULL,
    receiver_phone character varying(30) NOT NULL,
    shipping_address character varying(500) NOT NULL,
    payment_method character varying(20) NOT NULL,
    payment_status character varying(20) NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    shipper_id bigint,
    shipper_assigned_at timestamp with time zone,
    delivered_at timestamp with time zone,
    delivery_failure_reason character varying(500),
    delivery_failed_at timestamp with time zone,
    delivery_attempt_count integer DEFAULT 0 NOT NULL,
    branch_id bigint,
    shipping_distance_km double precision,
    shipping_lat double precision,
    shipping_lng double precision,
    shipper_lat double precision,
    shipper_lng double precision,
    shipper_location_updated_at timestamp with time zone,
    voucher_id bigint,
    voucher_code character varying(40),
    order_channel character varying(20) DEFAULT 'ONLINE'::character varying NOT NULL,
    member_discount bigint DEFAULT 0 NOT NULL,
    member_tier character varying(20),
    created_by_staff_id bigint,
    shipping_voucher_id bigint,
    shipping_voucher_code character varying(40),
    shipping_discount bigint DEFAULT 0 NOT NULL,
    shipper_current_road character varying(255),
    shipper_name character varying(150),
    shipper_phone character varying(30),
    branch_name character varying(150),
    CONSTRAINT orders_delivery_attempt_count_check CHECK ((delivery_attempt_count >= 0)),
    CONSTRAINT orders_discount_check CHECK ((discount >= 0)),
    CONSTRAINT orders_member_discount_check CHECK ((member_discount >= 0)),
    CONSTRAINT orders_order_channel_check CHECK (((order_channel)::text = ANY ((ARRAY['ONLINE'::character varying, 'POS'::character varying])::text[]))),
    CONSTRAINT orders_payment_method_check CHECK (((payment_method)::text = ANY ((ARRAY['COD'::character varying, 'PAYOS'::character varying, 'CASH'::character varying])::text[]))),
    CONSTRAINT orders_payment_status_check CHECK (((payment_status)::text = ANY ((ARRAY['PENDING'::character varying, 'PAID'::character varying, 'FAILED'::character varying, 'REFUNDED'::character varying])::text[]))),
    CONSTRAINT orders_shipping_discount_check CHECK ((shipping_discount >= 0)),
    CONSTRAINT orders_shipping_fee_check CHECK ((shipping_fee >= 0)),
    CONSTRAINT orders_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING_PAYMENT'::character varying, 'CONFIRMED'::character varying, 'PROCESSING'::character varying, 'READY_FOR_SHIPPING'::character varying, 'SHIPPING'::character varying, 'DELIVERY_FAILED'::character varying, 'COMPLETED'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT orders_subtotal_check CHECK ((subtotal >= 0)),
    CONSTRAINT orders_total_check CHECK ((total >= 0))
);


--
-- Name: orders_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.orders ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.orders_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: outbox_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.outbox_events (
    id bigint NOT NULL,
    event_id character varying(64) NOT NULL,
    aggregate_type character varying(60) NOT NULL,
    aggregate_id character varying(64) NOT NULL,
    event_type character varying(80) NOT NULL,
    topic character varying(120) NOT NULL,
    payload_json text NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    published_at timestamp with time zone,
    retry_count integer DEFAULT 0 NOT NULL
);


--
-- Name: outbox_events_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.outbox_events_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: outbox_events_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.outbox_events_id_seq OWNED BY public.outbox_events.id;


--
-- Name: password_reset_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.password_reset_tokens (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    used_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: password_reset_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.password_reset_tokens ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.password_reset_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: payments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.payments (
    id bigint NOT NULL,
    order_id bigint,
    booking_id bigint,
    payment_type character varying(30) NOT NULL,
    provider character varying(20) NOT NULL,
    txn_ref character varying(64) NOT NULL,
    amount bigint NOT NULL,
    status character varying(20) NOT NULL,
    raw_response jsonb,
    paid_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    refund_bank_code character varying(32),
    refund_bank_name character varying(120),
    refund_account_number character varying(40),
    refund_account_name character varying(120),
    refund_submitted_at timestamp with time zone,
    refunded_at timestamp with time zone,
    order_code character varying(40),
    booking_code character varying(40),
    user_id bigint,
    CONSTRAINT payments_amount_check CHECK ((amount > 0)),
    CONSTRAINT payments_check CHECK (((order_id IS NOT NULL) <> (booking_id IS NOT NULL))),
    CONSTRAINT payments_payment_type_check CHECK (((payment_type)::text = ANY ((ARRAY['ORDER_FULL'::character varying, 'BOOKING_DEPOSIT'::character varying, 'BOOKING_BALANCE'::character varying])::text[]))),
    CONSTRAINT payments_provider_check CHECK (((provider)::text = ANY ((ARRAY['PAYOS'::character varying, 'COD'::character varying, 'CASH'::character varying])::text[]))),
    CONSTRAINT payments_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'SUCCESS'::character varying, 'FAILED'::character varying, 'REFUND_PENDING'::character varying, 'REFUNDED'::character varying])::text[])))
);


--
-- Name: payments_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.payments ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.payments_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pet_vaccinations; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pet_vaccinations (
    id bigint NOT NULL,
    pet_id bigint NOT NULL,
    vaccine_name character varying(150) NOT NULL,
    type character varying(20) NOT NULL,
    vaccinated_at date NOT NULL,
    next_due_at date,
    image_url text,
    source character varying(20) DEFAULT 'MANUAL'::character varying NOT NULL,
    note text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT pet_vaccinations_check CHECK (((next_due_at IS NULL) OR (next_due_at >= vaccinated_at))),
    CONSTRAINT pet_vaccinations_source_check CHECK (((source)::text = ANY ((ARRAY['MANUAL'::character varying, 'OCR'::character varying])::text[]))),
    CONSTRAINT pet_vaccinations_type_check CHECK (((type)::text = ANY ((ARRAY['VACCINE'::character varying, 'DEWORMING'::character varying])::text[])))
);


--
-- Name: pet_vaccinations_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.pet_vaccinations ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.pet_vaccinations_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: pets; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.pets (
    id bigint NOT NULL,
    owner_id bigint NOT NULL,
    name character varying(150) NOT NULL,
    species character varying(20) NOT NULL,
    breed character varying(120),
    gender character varying(20),
    birth_date date,
    weight_kg numeric(5,2),
    coat_type character varying(20),
    allergen_tags text[] DEFAULT '{}'::text[] NOT NULL,
    allergies text,
    health_notes text,
    avatar_url text,
    deleted_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT pets_coat_type_check CHECK (((coat_type)::text = ANY ((ARRAY['SHORT'::character varying, 'LONG'::character varying, 'CURLY'::character varying])::text[]))),
    CONSTRAINT pets_gender_check CHECK (((gender)::text = ANY ((ARRAY['MALE'::character varying, 'FEMALE'::character varying, 'UNKNOWN'::character varying])::text[]))),
    CONSTRAINT pets_species_check CHECK (((species)::text = ANY ((ARRAY['DOG'::character varying, 'CAT'::character varying, 'OTHER'::character varying])::text[]))),
    CONSTRAINT pets_weight_kg_check CHECK (((weight_kg > (0)::numeric) AND (weight_kg <= (150)::numeric)))
);


--
-- Name: pets_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.pets ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.pets_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: processed_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.processed_events (
    event_id character varying(64) NOT NULL,
    consumer_group character varying(80) NOT NULL,
    processed_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: product_images; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_images (
    id bigint NOT NULL,
    product_id bigint NOT NULL,
    url text NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL
);


--
-- Name: product_images_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.product_images ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.product_images_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: product_reviews; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_reviews (
    id bigint NOT NULL,
    product_id bigint NOT NULL,
    customer_id bigint NOT NULL,
    rating smallint NOT NULL,
    comment text,
    verified_purchase boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    admin_reply text,
    admin_replied_at timestamp with time zone,
    admin_replied_by bigint,
    author_name character varying(150),
    CONSTRAINT product_reviews_rating_check CHECK (((rating >= 1) AND (rating <= 5)))
);


--
-- Name: product_reviews_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.product_reviews_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: product_reviews_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.product_reviews_id_seq OWNED BY public.product_reviews.id;


--
-- Name: product_variants; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_variants (
    id bigint NOT NULL,
    product_id bigint NOT NULL,
    sku character varying(80) NOT NULL,
    name character varying(120) NOT NULL,
    price bigint NOT NULL,
    stock_qty integer DEFAULT 0 NOT NULL,
    version integer DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT product_variants_price_check CHECK ((price >= 0)),
    CONSTRAINT product_variants_stock_qty_check CHECK ((stock_qty >= 0))
);


--
-- Name: product_variants_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.product_variants ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.product_variants_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.products (
    id bigint NOT NULL,
    category_id bigint NOT NULL,
    brand_id bigint,
    name character varying(200) NOT NULL,
    slug character varying(220) NOT NULL,
    description text,
    target_species character varying(20) NOT NULL,
    target_age_group character varying(20) NOT NULL,
    is_consumable boolean DEFAULT true NOT NULL,
    allergen_tags text[] DEFAULT '{}'::text[] NOT NULL,
    ingredients text,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    deleted_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT products_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'HIDDEN'::character varying])::text[]))),
    CONSTRAINT products_target_age_group_check CHECK (((target_age_group)::text = ANY ((ARRAY['PUPPY_KITTEN'::character varying, 'ADULT'::character varying, 'SENIOR'::character varying, 'ALL'::character varying])::text[]))),
    CONSTRAINT products_target_species_check CHECK (((target_species)::text = ANY ((ARRAY['DOG'::character varying, 'CAT'::character varying, 'ALL'::character varying])::text[])))
);


--
-- Name: products_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.products ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.products_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: refresh_tokens; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.refresh_tokens (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    token_hash character varying(64) NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    revoked boolean DEFAULT false NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: refresh_tokens_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.refresh_tokens ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.refresh_tokens_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: registration_otps; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.registration_otps (
    id bigint NOT NULL,
    email character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(150) NOT NULL,
    phone character varying(30),
    otp_hash character varying(64) NOT NULL,
    attempt_count integer DEFAULT 0 NOT NULL,
    resend_count integer DEFAULT 0 NOT NULL,
    expires_at timestamp with time zone NOT NULL,
    last_sent_at timestamp with time zone DEFAULT now() NOT NULL,
    consumed_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT registration_otps_attempt_count_check CHECK ((attempt_count >= 0)),
    CONSTRAINT registration_otps_resend_count_check CHECK ((resend_count >= 0))
);


--
-- Name: registration_otps_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.registration_otps ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.registration_otps_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: reminders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.reminders (
    id bigint NOT NULL,
    user_id bigint NOT NULL,
    pet_id bigint NOT NULL,
    vaccination_id bigint NOT NULL,
    remind_at timestamp with time zone NOT NULL,
    channel character varying(20) NOT NULL,
    status character varying(20) NOT NULL,
    sent_at timestamp with time zone,
    error_message text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT reminders_channel_check CHECK (((channel)::text = ANY ((ARRAY['EMAIL'::character varying, 'IN_APP'::character varying])::text[]))),
    CONSTRAINT reminders_status_check CHECK (((status)::text = ANY ((ARRAY['PENDING'::character varying, 'SENT'::character varying, 'FAILED'::character varying, 'CANCELLED'::character varying])::text[])))
);


--
-- Name: reminders_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.reminders ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.reminders_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: service_price_rules; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_price_rules (
    id bigint NOT NULL,
    service_id bigint NOT NULL,
    species character varying(20) NOT NULL,
    min_weight_kg numeric(5,2) NOT NULL,
    max_weight_kg numeric(5,2) NOT NULL,
    price bigint NOT NULL,
    duration_minutes integer NOT NULL,
    CONSTRAINT service_price_rules_check CHECK ((max_weight_kg >= min_weight_kg)),
    CONSTRAINT service_price_rules_duration_minutes_check CHECK ((duration_minutes > 0)),
    CONSTRAINT service_price_rules_min_weight_kg_check CHECK ((min_weight_kg >= (0)::numeric)),
    CONSTRAINT service_price_rules_price_check CHECK ((price >= 0)),
    CONSTRAINT service_price_rules_species_check CHECK (((species)::text = ANY ((ARRAY['DOG'::character varying, 'CAT'::character varying, 'ALL'::character varying])::text[])))
);


--
-- Name: service_price_rules_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.service_price_rules ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.service_price_rules_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: services; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.services (
    id bigint NOT NULL,
    name character varying(150) NOT NULL,
    type character varying(20) NOT NULL,
    description text,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT services_type_check CHECK (((type)::text = ANY ((ARRAY['SPA'::character varying, 'GROOMING'::character varying, 'HOTEL'::character varying])::text[])))
);


--
-- Name: services_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.services ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.services_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: site_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.site_settings (
    setting_key character varying(64) NOT NULL,
    setting_value character varying(120) NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_by bigint
);


--
-- Name: staff_shifts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.staff_shifts (
    id bigint NOT NULL,
    staff_id bigint NOT NULL,
    day_of_week smallint NOT NULL,
    start_time time without time zone NOT NULL,
    end_time time without time zone NOT NULL,
    CONSTRAINT staff_shifts_check CHECK ((end_time > start_time)),
    CONSTRAINT staff_shifts_day_of_week_check CHECK (((day_of_week >= 1) AND (day_of_week <= 7)))
);


--
-- Name: staff_shifts_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.staff_shifts ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.staff_shifts_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: store_branches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.store_branches (
    id bigint NOT NULL,
    name character varying(150) NOT NULL,
    is_headquarters boolean DEFAULT false NOT NULL,
    address character varying(400) NOT NULL,
    phone character varying(30) NOT NULL,
    latitude double precision NOT NULL,
    longitude double precision NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: store_branches_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.store_branches ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.store_branches_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: support_messages; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.support_messages (
    id bigint NOT NULL,
    ticket_id bigint NOT NULL,
    sender_id bigint NOT NULL,
    sender_role character varying(20) NOT NULL,
    content text NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    sender_name character varying(150)
);


--
-- Name: support_messages_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.support_messages ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.support_messages_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: support_tickets; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.support_tickets (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    customer_id bigint NOT NULL,
    subject character varying(200) NOT NULL,
    status character varying(20) NOT NULL,
    unread_by_customer boolean DEFAULT false NOT NULL,
    unread_by_admin boolean DEFAULT true NOT NULL,
    last_message_at timestamp with time zone DEFAULT now() NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    customer_name character varying(150),
    customer_email character varying(255),
    CONSTRAINT support_tickets_status_check CHECK (((status)::text = ANY ((ARRAY['OPEN'::character varying, 'ANSWERED'::character varying, 'CLOSED'::character varying])::text[])))
);


--
-- Name: support_tickets_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.support_tickets ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.support_tickets_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id bigint NOT NULL,
    email character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(150) NOT NULL,
    phone character varying(30),
    avatar_url text,
    role character varying(20) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    total_spent bigint DEFAULT 0 NOT NULL,
    membership_tier character varying(20) DEFAULT 'BRONZE'::character varying NOT NULL,
    CONSTRAINT users_membership_tier_check CHECK (((membership_tier)::text = ANY ((ARRAY['BRONZE'::character varying, 'SILVER'::character varying, 'GOLD'::character varying, 'PLATINUM'::character varying, 'DIAMOND'::character varying])::text[]))),
    CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['ADMIN'::character varying, 'SALES'::character varying, 'GROOMER'::character varying, 'SHIPPER'::character varying, 'CUSTOMER'::character varying])::text[]))),
    CONSTRAINT users_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'LOCKED'::character varying])::text[]))),
    CONSTRAINT users_total_spent_check CHECK ((total_spent >= 0))
);


--
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.users ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.users_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: vouchers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.vouchers (
    id bigint NOT NULL,
    code character varying(40) NOT NULL,
    name character varying(150) NOT NULL,
    description character varying(500),
    discount_type character varying(20) NOT NULL,
    discount_value bigint NOT NULL,
    max_discount_amount bigint,
    min_order_amount bigint DEFAULT 0 NOT NULL,
    usage_limit integer NOT NULL,
    used_count integer DEFAULT 0 NOT NULL,
    starts_at timestamp with time zone NOT NULL,
    ends_at timestamp with time zone NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    voucher_scope character varying(20) DEFAULT 'ORDER'::character varying NOT NULL,
    CONSTRAINT vouchers_check CHECK (((used_count >= 0) AND (used_count <= usage_limit))),
    CONSTRAINT vouchers_discount_type_check CHECK (((discount_type)::text = ANY ((ARRAY['PERCENT'::character varying, 'FIXED'::character varying, 'FREE_SHIP'::character varying])::text[]))),
    CONSTRAINT vouchers_discount_value_check CHECK (((((discount_type)::text = 'FREE_SHIP'::text) AND (discount_value >= 0)) OR (((discount_type)::text = ANY ((ARRAY['PERCENT'::character varying, 'FIXED'::character varying])::text[])) AND (discount_value > 0)))),
    CONSTRAINT vouchers_max_discount_amount_check CHECK (((max_discount_amount IS NULL) OR (max_discount_amount > 0))),
    CONSTRAINT vouchers_min_order_amount_check CHECK ((min_order_amount >= 0)),
    CONSTRAINT vouchers_usage_limit_check CHECK ((usage_limit > 0)),
    CONSTRAINT vouchers_voucher_scope_check CHECK (((voucher_scope)::text = ANY ((ARRAY['ORDER'::character varying, 'SHIPPING'::character varying])::text[])))
);


--
-- Name: vouchers_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.vouchers ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.vouchers_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: outbox_events id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.outbox_events ALTER COLUMN id SET DEFAULT nextval('public.outbox_events_id_seq'::regclass);


--
-- Name: product_reviews id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews ALTER COLUMN id SET DEFAULT nextval('public.product_reviews_id_seq'::regclass);


--
-- Data for Name: addresses; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.addresses (id, user_id, receiver_name, phone, province, district, ward, street, is_default, latitude, longitude) FROM stdin;
\.


--
-- Data for Name: booking_progress; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.booking_progress (id, booking_id, step, note, media_url, updated_by, created_at) FROM stdin;
\.


--
-- Data for Name: bookings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.bookings (id, code, customer_id, pet_id, service_id, groomer_id, start_time, end_time, status, total_amount, deposit_amount, hold_expires_at, note, version, created_at, updated_at, original_amount, member_discount, member_tier, customer_name, customer_phone, pet_name, pet_species, pet_weight_kg, groomer_name, groomer_email) FROM stdin;
\.


--
-- Data for Name: brands; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.brands (id, name, logo_url, created_at) FROM stdin;
1	Royal Canin	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg	2026-12-28 08:32:00.940874+00
2	SmartHeart	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg	2026-12-28 08:32:00.940874+00
3	Whiskas	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg	2026-12-28 08:32:00.940874+00
4	Me-O	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg	2026-12-28 08:32:00.940874+00
5	SOS	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg	2026-12-28 08:32:00.940874+00
6	Mochi Pet Studio	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg	2026-12-28 08:32:00.940874+00
\.


--
-- Data for Name: cart_items; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.cart_items (id, cart_id, variant_id, quantity, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: carts; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.carts (id, user_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: categories; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.categories (id, parent_id, name, slug, created_at) FROM stdin;
1	\N	Thức ăn thú cưng	thuc-an-thu-cung	2026-12-28 08:32:00.940874+00
2	\N	Chăm sóc & Vệ sinh	cham-soc-ve-sinh	2026-12-28 08:32:00.940874+00
3	\N	Phụ kiện & Đồ chơi	phu-kien-do-choi	2026-12-28 08:32:00.940874+00
4	1	Thức ăn cho mèo	thuc-an-cho-meo	2026-12-28 08:32:00.940874+00
5	1	Thức ăn cho chó	thuc-an-cho-cho	2026-12-28 08:32:00.940874+00
6	2	Sữa tắm & Dưỡng lông	sua-tam-duong-long	2026-12-28 08:32:00.940874+00
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	init auth tables	SQL	V1__init_auth_tables.sql	-899085308	petcare	2026-12-28 15:32:00.694406	68	t
2	2	seed admin user	SQL	V2__seed_admin_user.sql	-1208761474	petcare	2026-12-28 15:32:00.802184	16	t
3	3	addresses default unique index	SQL	V3__addresses_default_unique_index.sql	781953640	petcare	2026-12-28 15:32:00.833885	10	t
4	4	init pet and vaccination tables	SQL	V4__init_pet_and_vaccination_tables.sql	1338604107	petcare	2026-12-28 15:32:00.851267	14	t
5	5	init catalog and inventory tables	SQL	V5__init_catalog_and_inventory_tables.sql	-374699764	petcare	2026-12-28 15:32:00.874456	31	t
6	6	seed catalog data	SQL	V6__seed_catalog_data.sql	-168497396	petcare	2026-12-28 15:32:00.913458	21	t
7	7	init cart order and payment tables	SQL	V7__init_cart_order_and_payment_tables.sql	-663076052	petcare	2026-12-28 15:32:00.967523	55	t
8	8	init booking and service tables	SQL	V8__init_booking_and_service_tables.sql	-1359150550	petcare	2026-12-28 15:32:01.02967	34	t
9	9	seed services data	SQL	V9__seed_services_data.sql	-1421352908	petcare	2026-12-28 15:32:01.072323	3	t
10	10	init progress and notification tables	SQL	V10__init_progress_and_notification_tables.sql	1906823535	petcare	2026-12-28 15:32:01.080615	10	t
11	11	init reminders and report indexes	SQL	V11__init_reminders_and_report_indexes.sql	2095605455	petcare	2026-12-28 15:32:01.095963	12	t
12	12	replace vnpay with payos	SQL	V12__replace_vnpay_with_payos.sql	1386856158	petcare	2026-12-28 15:32:01.113314	3	t
13	13	init registration otps	SQL	V13__init_registration_otps.sql	714283422	petcare	2026-12-28 15:32:01.120859	6	t
14	14	add refund bank details to payments	SQL	V14__add_refund_bank_details_to_payments.sql	526483589	petcare	2026-12-28 15:32:01.131321	1	t
15	15	add shipper role and order shipping flow	SQL	V15__add_shipper_role_and_order_shipping_flow.sql	-1886670183	petcare	2026-12-28 15:32:01.137252	5	t
16	16	add order delivery failed flow	SQL	V16__add_order_delivery_failed_flow.sql	2021729369	petcare	2026-12-28 15:32:01.147155	2	t
17	17	add branches vouchers and order tracking	SQL	V17__add_branches_vouchers_and_order_tracking.sql	-1126039796	petcare	2026-12-28 15:32:01.15389	13	t
18	18	add support tickets tables	SQL	V18__add_support_tickets_tables.sql	691691387	petcare	2026-12-28 15:32:01.172187	17	t
19	19	add site theme setting	SQL	V19__add_site_theme_setting.sql	1062574666	petcare	2026-12-28 15:32:01.194874	3	t
20	20	add product reviews table	SQL	V20__add_product_reviews_table.sql	542510454	petcare	2026-12-28 15:32:01.201888	7	t
21	21	add admin reply to product reviews	SQL	V21__add_admin_reply_to_product_reviews.sql	1010695969	petcare	2026-12-28 15:32:01.212897	1	t
22	22	add pos cash orders	SQL	V22__add_pos_cash_orders.sql	-230584936	petcare	2026-12-28 15:32:01.218348	3	t
23	23	add membership tiers	SQL	V23__add_membership_tiers.sql	1714919130	petcare	2026-12-28 15:32:01.225938	13	t
24	24	upgrade vouchers shipping and stacking	SQL	V24__upgrade_vouchers_shipping_and_stacking.sql	-994587829	petcare	2026-12-28 15:32:01.244474	4	t
25	25	decouple cross cluster snapshots and outbox	SQL	V25__decouple_cross_cluster_snapshots_and_outbox.sql	-466738031	petcare	2026-12-28 15:32:01.252587	25	t
26	26	update seeded product images cloudinary	SQL	V26__update_seeded_product_images_cloudinary.sql	2063765819	petcare	2026-12-28 15:32:01.282951	5	t
\.


--
-- Data for Name: inventory_movements; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.inventory_movements (id, variant_id, delta, reason, ref_id, note, created_by, created_at) FROM stdin;
1	1	35	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
2	2	20	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
3	3	28	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
4	4	14	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
5	5	12	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
6	6	4	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
7	7	10	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
8	8	3	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
9	9	40	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
10	10	16	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
11	11	32	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
12	12	18	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
13	13	22	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
14	14	9	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
15	15	45	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
16	16	20	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
17	17	30	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
18	18	15	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
19	19	38	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
20	20	17	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
21	21	34	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
22	22	19	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
23	23	16	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
24	24	8	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
25	25	42	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
26	26	24	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
27	27	39	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
28	28	11	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
29	29	60	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
30	30	25	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
31	31	21	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
32	32	7	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
33	33	26	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
34	34	13	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
35	35	32	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
36	36	4	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
37	37	50	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
38	38	14	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
39	39	24	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
40	40	18	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
41	41	48	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
42	42	55	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
43	43	19	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
44	44	36	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
45	45	16	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
46	46	3	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
47	47	34	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
48	48	44	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
49	49	42	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
50	50	65	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
51	51	29	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
52	52	23	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
53	53	27	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
54	54	20	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
55	55	24	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
56	56	31	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
57	57	28	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
58	58	25	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
59	59	22	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
60	60	30	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
61	61	26	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
62	62	17	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
63	63	33	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
64	64	52	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
65	65	21	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
66	66	24	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
67	67	29	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
68	68	37	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
69	69	40	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
70	70	4	IMPORT	\N	Nhập kho khởi tạo hệ thống	\N	2026-12-28 08:32:00.940874+00
\.


--
-- Data for Name: membership_transactions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.membership_transactions (id, user_id, source_type, source_id, source_code, amount, tier_before, tier_after, created_at) FROM stdin;
\.


--
-- Data for Name: notifications; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.notifications (id, user_id, type, title, content, link, is_read, created_at) FROM stdin;
\.


--
-- Data for Name: order_items; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.order_items (id, order_id, variant_id, product_name, variant_name, sku, unit_price, quantity) FROM stdin;
\.


--
-- Data for Name: orders; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.orders (id, code, user_id, status, subtotal, shipping_fee, discount, total, receiver_name, receiver_phone, shipping_address, payment_method, payment_status, note, created_at, updated_at, shipper_id, shipper_assigned_at, delivered_at, delivery_failure_reason, delivery_failed_at, delivery_attempt_count, branch_id, shipping_distance_km, shipping_lat, shipping_lng, shipper_lat, shipper_lng, shipper_location_updated_at, voucher_id, voucher_code, order_channel, member_discount, member_tier, created_by_staff_id, shipping_voucher_id, shipping_voucher_code, shipping_discount, shipper_current_road, shipper_name, shipper_phone, branch_name) FROM stdin;
\.


--
-- Data for Name: outbox_events; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.outbox_events (id, event_id, aggregate_type, aggregate_id, event_type, topic, payload_json, created_at, published_at, retry_count) FROM stdin;
\.


--
-- Data for Name: password_reset_tokens; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.password_reset_tokens (id, user_id, token_hash, expires_at, used_at, created_at) FROM stdin;
\.


--
-- Data for Name: payments; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.payments (id, order_id, booking_id, payment_type, provider, txn_ref, amount, status, raw_response, paid_at, created_at, refund_bank_code, refund_bank_name, refund_account_number, refund_account_name, refund_submitted_at, refunded_at, order_code, booking_code, user_id) FROM stdin;
\.


--
-- Data for Name: pet_vaccinations; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.pet_vaccinations (id, pet_id, vaccine_name, type, vaccinated_at, next_due_at, image_url, source, note, created_at) FROM stdin;
\.


--
-- Data for Name: pets; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.pets (id, owner_id, name, species, breed, gender, birth_date, weight_kg, coat_type, allergen_tags, allergies, health_notes, avatar_url, deleted_at, created_at) FROM stdin;
\.


--
-- Data for Name: processed_events; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.processed_events (event_id, consumer_group, processed_at) FROM stdin;
\.


--
-- Data for Name: product_images; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_images (id, product_id, url, sort_order) FROM stdin;
1	1	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-poodle-adult.jpg	0
2	2	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-royal-canin-mini-puppy.jpg	0
3	3	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446257/hat-royal-canin-maxi-adult.jpg	0
4	4	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446260/hat-royal-canin-medium-ageing-10.jpg	0
9	9	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/hat-smartheart-vi-bo-nuong-cho-cho.jpg	0
10	10	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446263/hat-smartheart-gold-puppy-ga-trung.jpg	0
11	11	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/pate-smartheart-thit-cuu-gao-cho-cho.jpg	0
27	27	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006037/hat-mochi-grain-free-ca-hoi-khoai-lang.jpg	0
28	28	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446269/pate-mochi-thit-bo-ham-rau-cu-cho-cho.jpg	0
29	29	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446448/xuong-gam-sach-rang-vi-bac-ha-mochi.jpg	0
30	30	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006038/banh-thuong-say-lanh-uc-ga-mochi.jpg	0
31	31	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446282/banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi.jpg	0
12	12	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446286/pate-smartheart-thit-heo-gan-cho-cho-con.jpg	0
32	32	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446289/sua-bot-dinh-duong-mochi-puppy-milk.jpg	0
5	5	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-royal-canin-indoor-27-cho-meo.jpg	0
6	6	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006067/hat-royal-canin-kitten-36-cho-meo-con.jpg	0
7	7	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446451/hat-royal-canin-british-shorthair-adult.jpg	0
8	8	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446457/hat-royal-canin-ageing-12-meo-cao-tuoi.jpg	0
13	13	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/hat-whiskas-ca-ngu-meo-truong-thanh.jpg	0
14	14	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446461/hat-whiskas-junior-ca-bien-sua-meo-con.png	0
15	15	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006040/pate-whiskas-80g-ca-thu-ca-ngu.jpg	0
16	16	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/hat-me-o-vi-hai-san-cho-meo.jpg	0
17	17	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sup-thuong-me-o-creamy-ca-ngu-so-diep.jpg	0
18	18	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446292/pate-me-o-vi-ga-gan-meo-con.jpg	0
33	33	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446295/hat-mochi-grain-free-thit-vit-ca-tuyet-meo.jpg	0
34	34	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446298/pate-mochi-ca-hoi-tuoi-bi-do-meo.jpg	0
35	35	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446300/sup-thuong-mochi-uc-ga-trung-cut.jpg	0
36	36	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446463/gel-dinh-duong-tieu-bui-long-mochi.jpg	0
47	47	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446465/men-vi-sinh-tieu-hoa-mochi-probiotic.jpg	0
48	48	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446469/dau-ca-hoi-na-uy-ep-lanh-mochi-omega.jpg	0
49	49	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446472/vien-nhai-bo-sung-canxi-vitamin-d3-mochi.jpg	0
50	50	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446475/bot-thit-bo-say-lanh-rac-com-mochi.jpg	0
19	19	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006041/sua-tam-sos-do-cho-long-nau-do.jpg	0
20	20	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446514/sua-tam-sos-trang-lam-sang-long.png	0
21	21	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-duong-mem-muot-long-dai.jpg	0
22	22	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006042/sua-tam-sos-xanh-la-ngua-ve-ran.jpg	0
23	23	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446531/sua-tam-sos-hong-tao-phong-poodle.png	0
24	24	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446533/sua-tam-kho-bot-tuyet-mochi.jpg	0
25	25	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446535/xit-duong-long-chong-roi-mochi-silk-mist.webp	0
26	26	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446537/dau-xa-phuc-hoi-long-mochi-botanical.webp	0
43	43	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006043/cat-dau-nanh-mochi-tofu-tra-xanh.jpg	0
44	44	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446540/dung-dich-ve-sinh-tai-mochi-ear-care.jpg	0
45	45	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446542/khan-uot-lau-mat-mui-mochi-100-to.jpg	0
46	46	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446545/xit-khu-khuan-khu-mui-chuong-trai-mochi.jpg	0
37	37	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/bat-an-doi-inox-chong-truot-mochi.jpg	0
38	38	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006072/luoc-chai-long-rung-tu-day-long-mochi.jpg	0
39	39	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446547/bong-cao-su-nhoi-thuc-an-cho-cho.jpg	0
40	40	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/can-cau-meo-gan-long-vu-chuong-mochi.jpg	0
41	41	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798006071/day-dat-yem-thoang-khi-phan-quang-mochi.jpg	0
42	42	https://res.cloudinary.com/dxd5dmptq/image/upload/v1798446549/dem-nam-mua-he-vai-lanh-mochi-cushion.jpg	0
\.


--
-- Data for Name: product_reviews; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_reviews (id, product_id, customer_id, rating, comment, verified_purchase, created_at, updated_at, admin_reply, admin_replied_at, admin_replied_by, author_name) FROM stdin;
\.


--
-- Data for Name: product_variants; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_variants (id, product_id, sku, name, price, stock_qty, version, created_at) FROM stdin;
1	1	MOCHI-001	Túi 500g	165000	35	0	2026-12-28 08:32:00.940874+00
2	1	MOCHI-002	Túi 1.5kg	445000	20	0	2026-12-28 08:32:00.940874+00
3	2	MOCHI-003	Túi 800g	225000	28	0	2026-12-28 08:32:00.940874+00
4	2	MOCHI-004	Túi 2kg	520000	14	0	2026-12-28 08:32:00.940874+00
5	3	MOCHI-005	Túi 4kg	790000	12	0	2026-12-28 08:32:00.940874+00
6	3	MOCHI-006	Bao 15kg	2450000	4	0	2026-12-28 08:32:00.940874+00
7	4	MOCHI-007	Túi 3kg	690000	10	0	2026-12-28 08:32:00.940874+00
8	4	MOCHI-008	Bao 15kg	2650000	3	0	2026-12-28 08:32:00.940874+00
9	9	MOCHI-009	Túi 1.5kg	125000	40	0	2026-12-28 08:32:00.940874+00
10	9	MOCHI-010	Bao 10kg	680000	16	0	2026-12-28 08:32:00.940874+00
11	10	MOCHI-011	Túi 1kg	145000	32	0	2026-12-28 08:32:00.940874+00
12	10	MOCHI-012	Túi 3kg	390000	18	0	2026-12-28 08:32:00.940874+00
13	27	MOCHI-013	Túi 1.5kg	320000	22	0	2026-12-28 08:32:00.940874+00
14	27	MOCHI-014	Túi 5kg	950000	9	0	2026-12-28 08:32:00.940874+00
15	29	MOCHI-015	Gói 120g (6 thanh)	65000	45	0	2026-12-28 08:32:00.940874+00
16	29	MOCHI-016	Hộp 360g (18 thanh)	175000	20	0	2026-12-28 08:32:00.940874+00
17	30	MOCHI-017	Hũ 80g	95000	30	0	2026-12-28 08:32:00.940874+00
18	30	MOCHI-018	Hũ 200g	210000	15	0	2026-12-28 08:32:00.940874+00
19	5	MOCHI-019	Túi 400g	135000	38	0	2026-12-28 08:32:00.940874+00
20	5	MOCHI-020	Túi 2kg	540000	17	0	2026-12-28 08:32:00.940874+00
21	6	MOCHI-021	Túi 400g	145000	34	0	2026-12-28 08:32:00.940874+00
22	6	MOCHI-022	Túi 2kg	565000	19	0	2026-12-28 08:32:00.940874+00
23	7	MOCHI-023	Túi 2kg	590000	16	0	2026-12-28 08:32:00.940874+00
24	7	MOCHI-024	Túi 4kg	1120000	8	0	2026-12-28 08:32:00.940874+00
25	13	MOCHI-025	Túi 1.2kg	118000	42	0	2026-12-28 08:32:00.940874+00
26	13	MOCHI-026	Túi 3kg	275000	24	0	2026-12-28 08:32:00.940874+00
27	16	MOCHI-027	Túi 1.2kg	115000	39	0	2026-12-28 08:32:00.940874+00
28	16	MOCHI-028	Túi 7kg	595000	11	0	2026-12-28 08:32:00.940874+00
29	17	MOCHI-029	Gói 4 tuýp (60g)	38000	60	0	2026-12-28 08:32:00.940874+00
30	17	MOCHI-030	Hộp 20 tuýp (300g)	175000	25	0	2026-12-28 08:32:00.940874+00
31	33	MOCHI-031	Túi 1.5kg	340000	21	0	2026-12-28 08:32:00.940874+00
32	33	MOCHI-032	Túi 5kg	990000	7	0	2026-12-28 08:32:00.940874+00
33	48	MOCHI-033	Chai 150ml	185000	26	0	2026-12-28 08:32:00.940874+00
34	48	MOCHI-034	Chai 300ml	330000	13	0	2026-12-28 08:32:00.940874+00
35	19	MOCHI-035	Chai 530ml	115000	32	0	2026-12-28 08:32:00.940874+00
36	19	MOCHI-036	Can 3.8L	520000	4	0	2026-12-28 08:32:00.940874+00
37	43	MOCHI-037	Túi 6L (2.5kg)	95000	50	0	2026-12-28 08:32:00.940874+00
38	43	MOCHI-038	Thùng 6 túi x 6L	540000	14	0	2026-12-28 08:32:00.940874+00
39	41	MOCHI-039	Size S (Dưới 5kg)	125000	24	0	2026-12-28 08:32:00.940874+00
40	41	MOCHI-040	Size M (5-12kg)	145000	18	0	2026-12-28 08:32:00.940874+00
41	11	MOCHI-041	Lon 400g	42000	48	0	2026-12-28 08:32:00.940874+00
42	28	MOCHI-042	Hộp 150g	35000	55	0	2026-12-28 08:32:00.940874+00
43	31	MOCHI-043	Túi 150g	110000	19	0	2026-12-28 08:32:00.940874+00
44	12	MOCHI-044	Lon 400g	40000	36	0	2026-12-28 08:32:00.940874+00
45	32	MOCHI-045	Lon 300g	215000	16	0	2026-12-28 08:32:00.940874+00
46	8	MOCHI-046	Túi 2kg	620000	3	0	2026-12-28 08:32:00.940874+00
47	14	MOCHI-047	Túi 1.1kg	120000	34	0	2026-12-28 08:32:00.940874+00
48	15	MOCHI-048	Lốc 6 túi x 80g	84000	44	0	2026-12-28 08:32:00.940874+00
49	18	MOCHI-049	Lon 400g	39000	42	0	2026-12-28 08:32:00.940874+00
50	34	MOCHI-050	Lon 85g	29000	65	0	2026-12-28 08:32:00.940874+00
51	35	MOCHI-051	Hộp 15 tuýp (225g)	149000	29	0	2026-12-28 08:32:00.940874+00
52	36	MOCHI-052	Tuýp 120g	165000	23	0	2026-12-28 08:32:00.940874+00
53	47	MOCHI-053	Hộp 20 gói x 2g	155000	27	0	2026-12-28 08:32:00.940874+00
54	49	MOCHI-054	Lọ 60 viên	195000	20	0	2026-12-28 08:32:00.940874+00
55	50	MOCHI-055	Hũ 100g	135000	24	0	2026-12-28 08:32:00.940874+00
56	20	MOCHI-056	Chai 530ml	115000	31	0	2026-12-28 08:32:00.940874+00
57	21	MOCHI-057	Chai 530ml	115000	28	0	2026-12-28 08:32:00.940874+00
58	22	MOCHI-058	Chai 530ml	118000	25	0	2026-12-28 08:32:00.940874+00
59	23	MOCHI-059	Chai 530ml	118000	22	0	2026-12-28 08:32:00.940874+00
60	24	MOCHI-060	Chai tạo bọt 180ml	145000	30	0	2026-12-28 08:32:00.940874+00
61	25	MOCHI-061	Chai xịt 200ml	135000	26	0	2026-12-28 08:32:00.940874+00
62	26	MOCHI-062	Chai 400ml	175000	17	0	2026-12-28 08:32:00.940874+00
63	44	MOCHI-063	Chai 120ml	110000	33	0	2026-12-28 08:32:00.940874+00
64	45	MOCHI-064	Gói 100 tờ	49000	52	0	2026-12-28 08:32:00.940874+00
65	46	MOCHI-065	Chai xịt 500ml	129000	21	0	2026-12-28 08:32:00.940874+00
66	37	MOCHI-066	Bộ đôi 2 x 400ml	159000	24	0	2026-12-28 08:32:00.940874+00
67	38	MOCHI-067	Bản tiêu chuẩn	139000	29	0	2026-12-28 08:32:00.940874+00
68	39	MOCHI-068	Đường kính 7.5cm	89000	37	0	2026-12-28 08:32:00.940874+00
69	40	MOCHI-069	Cần 45cm + 2 đầu thay	69000	40	0	2026-12-28 08:32:00.940874+00
70	42	MOCHI-070	Size L (65x50cm)	320000	4	0	2026-12-28 08:32:00.940874+00
\.


--
-- Data for Name: products; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.products (id, category_id, brand_id, name, slug, description, target_species, target_age_group, is_consumable, allergen_tags, ingredients, status, deleted_at, created_at) FROM stdin;
1	5	1	Hạt Royal Canin Poodle Adult	hat-royal-canin-poodle-adult	Thức ăn hạt khô chuyên biệt cho chó Poodle trưởng thành giúp duy trì độ xoăn mượt của bộ lông và bảo vệ sức khỏe răng miệng.	DOG	ADULT	t	{CHICKEN,GRAIN,SOY,EGG}	Protein gia cầm, bắp, gạo, mỡ động vật, dầu cá hồi, dầu đậu nành, vitamin và khoáng chất.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
2	5	1	Hạt Royal Canin Mini Puppy	hat-royal-canin-mini-puppy	Công thức dinh dưỡng giàu năng lượng cho chó con giống nhỏ từ 2 đến 10 tháng tuổi, hỗ trợ đề kháng và tiêu hóa khỏe mạnh.	DOG	PUPPY_KITTEN	t	{CHICKEN,GRAIN,DAIRY,SOY}	Thịt gà khử nước, gạo, bắp, protein sữa, dầu cá, chất xơ prebiotic FOS.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
3	5	1	Hạt Royal Canin Maxi Adult	hat-royal-canin-maxi-adult	Hạt khô cân bằng dưỡng chất cho chó giống lớn trên 26kg, bổ sung glucosamine bảo vệ xương khớp.	DOG	ADULT	t	{CHICKEN,PORK,GRAIN,FISH}	Protein gia cầm, thịt heo khử nước, lúa mì, dầu cá, sụn thủy phân.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
4	5	1	Hạt Royal Canin Medium Ageing 10+	hat-royal-canin-medium-ageing-10	Dinh dưỡng chống oxy hóa cho chó lớn tuổi trên 10 tuổi, giảm áp lực thận và duy trì sự linh hoạt.	DOG	SENIOR	t	{CHICKEN,GRAIN,FISH}	Gạo, thịt gà khử nước, yến mạch, dầu cá giàu EPA/DHA, chiết xuất cúc vạn thọ.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
5	4	1	Hạt Royal Canin Indoor 27 Cho Mèo Nuôi Trong Nhà	hat-royal-canin-indoor-27-meo-trong-nha	Kiểm soát mùi phân và hỗ trợ đào thải búi lông tự nhiên cho mèo trưởng thành sống trong nhà.	CAT	ADULT	t	{CHICKEN,GRAIN,SOY}	Protein gia cầm, gạo, lúa mì, bắp, chất xơ psyllium, dầu đậu nành.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
6	4	1	Hạt Royal Canin Kitten 36 Cho Mèo Con	hat-royal-canin-kitten-36-meo-con	Hạt nhỏ dễ nhai với phức hợp chống oxy hóa và đạm L.I.P dễ hấp thu cho mèo con dưới 12 tháng.	CAT	PUPPY_KITTEN	t	{CHICKEN,GRAIN,FISH,EGG}	Protein gia cầm, gạo, bột trứng, dầu cá, men bia, prebiotic MOS.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
7	4	1	Hạt Royal Canin British Shorthair Adult	hat-royal-canin-british-shorthair-adult	Thiết kế hạt hình bán nguyệt đặc biệt cho cấu trúc hàm mèo Anh lông ngắn, hỗ trợ tim mạch và cơ bắp.	CAT	ADULT	t	{CHICKEN,GRAIN,FISH,SEAFOOD}	Protein gia cầm, gạo, dầu cá, dầu nhuyễn thể, L-carnitine, taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
8	4	1	Hạt Royal Canin Ageing 12+ Cho Mèo Cao Tuổi	hat-royal-canin-ageing-12-meo-cao-tuoi	Hạt nhân mềm bên trong dễ nhai, hàm lượng phốt pho tối ưu giúp bảo vệ chức năng thận cho mèo trên 12 tuổi.	CAT	SENIOR	t	{CHICKEN,GRAIN,FISH}	Gạo, bắp, protein gia cầm, dầu cá, chiết xuất trà xanh, glucosamine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
9	5	2	Hạt SmartHeart Vị Bò Nướng Cho Chó Trưởng Thành	hat-smartheart-vi-bo-nuong-cho-cho	Hạt giòn thơm vị thịt bò nướng giúp chó ăn ngon miệng, cung cấp omega 3 & 6 cho làn da khỏe mạnh.	DOG	ADULT	t	{BEEF,GRAIN,SOY,CHICKEN}	Bột thịt bò, bột phụ phẩm gia cầm, ngô, cám gạo, dầu đậu nành, vitamin E.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
10	5	2	Hạt SmartHeart Gold Puppy Vị Gà & Trứng	hat-smartheart-gold-puppy-ga-trung	Dòng cao cấp dành cho chó con đang phát triển, bổ sung sữa non và DHA từ dầu cá biển.	DOG	PUPPY_KITTEN	t	{CHICKEN,EGG,DAIRY,GRAIN}	Thịt gà, bột trứng nguyên quả, sữa tách béo, gạo lứt, dầu cá biển.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
11	5	2	Pate SmartHeart Thịt Cừu & Gạo Cho Chó	pate-smartheart-thit-cuu-gao-cho-cho	Pate mềm mịn hương thịt cừu thơm ngon, dễ tiêu hóa cho chó kén ăn hoặc chó lớn tuổi.	DOG	ALL	t	{LAMB,GRAIN}	Thịt cừu, gan cừu, gạo trắng, nước dùng hầm xương, taurine và kẽm.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
12	5	2	Pate SmartHeart Thịt Heo & Gan Cho Chó Con	pate-smartheart-thit-heo-gan-cho-cho-con	Thức ăn ướt giàu sắt và đạm động vật, kích thích vị giác cho chó con tập ăn dặm.	DOG	PUPPY_KITTEN	t	{PORK}	Thịt heo, gan heo, nước dùng tự nhiên, dầu thực vật, vitamin A & D3.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
13	4	3	Hạt Whiskas Vị Cá Ngừ Cho Mèo Trưởng Thành	hat-whiskas-vi-ca-ngu-meo-truong-thanh	Hạt nhân kem thơm ngon kết hợp vị cá ngừ đại dương giàu omega 3 giúp lông mèo bóng mượt.	CAT	ADULT	t	{FISH,GRAIN,SOY}	Cá ngừ, ngũ cốc nguyên hạt, bột đậu nành, dầu cọ, taurine, vitamin E.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
14	4	3	Hạt Whiskas Junior Vị Cá Biển & Sữa Cho Mèo Con	hat-whiskas-junior-ca-bien-sua-meo-con	Bổ sung canxi, phốt pho và sữa cho mèo con từ 2 đến 12 tháng phát triển khung xương chắc khỏe.	CAT	PUPPY_KITTEN	t	{FISH,SEAFOOD,DAIRY,GRAIN}	Cá biển, bột tôm, bột sữa tách béo, bắp, gạo, taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
15	4	3	Pate Whiskas Túi 80g Vị Cá Thu & Cá Ngừ	pate-whiskas-tui-80g-ca-thu-ca-ngu	Sốt cá thu cá ngừ đậm đà cấp nước tốt cho mèo, hạn chế nguy cơ sỏi tiết niệu.	CAT	ALL	t	{FISH}	Cá thu, cá ngừ, nước dùng cá, chất làm đặc tự nhiên, vitamin B1 & E.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
16	4	4	Hạt Me-O Vị Hải Sản Cho Mèo Trưởng Thành	hat-me-o-vi-hai-san-meo-truong-thanh	Cân bằng natri thấp giúp bảo vệ thận, bổ sung taurine nuôi dưỡng thị lực sắc bén cho mèo.	CAT	ADULT	t	{SEAFOOD,FISH,GRAIN,SOY}	Bột cá biển, bột tôm cua, bắp, gạo, bột đậu nành, vitamin C & taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
17	4	4	Súp Thưởng Me-O Creamy Treats Vị Cá Ngừ & Sò Điệp	sup-thuong-me-o-creamy-ca-ngu-so-diep	Súp kem mịn dễ liếm, giúp gắn kết với mèo và bổ sung độ ẩm tức thì sau khi vận động.	CAT	ALL	t	{FISH,SEAFOOD}	Cá ngừ, sò điệp, tinh bột biến tính, dầu cá, taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
18	4	4	Pate Me-O Vị Gà & Gan Cho Mèo Con	pate-me-o-vi-ga-gan-meo-con	Pate nhuyễn mịn dễ tiêu hóa cho mèo con cai sữa, giàu đạm gà và khoáng chất.	CAT	PUPPY_KITTEN	t	{CHICKEN}	Thịt gà, gan gà, nước hầm, dầu hướng dương, vitamin E và taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
40	3	6	Cần Câu Mèo Gắn Lông Vũ & Chuông Nhỏ Mochi	can-cau-meo-gan-long-vu-mochi	Kích thích bản năng săn mồi và vận động mỗi ngày cho mèo nuôi trong nhà.	CAT	ALL	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
19	6	5	Sữa Tắm SOS Đỏ Chuyên Dụng Cho Chó Lông Nâu Đỏ	sua-tam-sos-do-cho-long-nau-do	Giữ màu lông nâu đỏ rực rỡ, làm sạch sâu dịu nhẹ và lưu hương hoa cỏ dễ chịu suốt nhiều ngày.	DOG	ALL	f	{}	Chiết xuất hoa trà, vitamin B5, glycerin dưỡng ẩm, tinh dầu thiên nhiên.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
20	6	5	Sữa Tắm SOS Trắng Làm Sáng Lông Cho Chó Mèo	sua-tam-sos-trang-lam-sang-long	Loại bỏ vết ố vàng trên lông trắng của Poodle, Samoyed và mèo Ba Tư mà không gây khô da.	ALL	ALL	f	{}	Chiết xuất lô hội, protein tơ tằm, vitamin E, hoạt chất làm sạch dịu nhẹ.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
21	6	5	Sữa Tắm SOS Xanh Dương Làm Mềm Mượt Lông Dài	sua-tam-sos-xanh-duong-mem-muot-long-dai	Giảm xơ rối, hỗ trợ chải lông dễ dàng và hạn chế gãy rụng cho chó mèo lông dài.	ALL	ALL	f	{}	Tinh dầu jojoba, collagen thủy phân, provitamin B5.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
22	6	5	Sữa Tắm SOS Xanh Lá Ngừa Ve Rận & Viêm Da	sua-tam-sos-xanh-la-ngua-ve-ran	Làm dịu vùng da mẩn ngứa, hỗ trợ loại bỏ ve bọ chét bằng tinh dầu tự nhiên an toàn.	DOG	ADULT	f	{}	Tinh dầu sả chanh, tràm trà, chiết xuất cúc La Mã.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
23	6	5	Sữa Tắm SOS Hồng Tạo Phồng Cho Chó Poodle & Bichon	sua-tam-sos-hong-tao-phong-poodle	Giúp sợi lông bồng bềnh tự nhiên, giữ nếp cắt tỉa lâu hơn sau khi spa.	DOG	ADULT	f	{}	Protein lúa mì thủy phân, tinh dầu hoa hồng, vitamin E.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
24	6	6	Sữa Tắm Khô Bọt Tuyết Mochi Không Cần Xả Nước	sua-tam-kho-bot-tuyet-mochi	Làm sạch nhanh chân, bụng và khử mùi hôi cho chó mèo sau khi đi dạo hoặc mới tiêm phòng.	ALL	PUPPY_KITTEN	f	{}	Nước tinh khiết, chiết xuất yến mạch, hoa cúc, tinh chất khử mùi thực vật.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
25	6	6	Xịt Dưỡng Lông Chống Rối Mochi Silk Mist	xit-duong-long-chong-roi-mochi-silk-mist	Xịt dưỡng cấp ẩm tức thì trước khi chải lông, giảm tĩnh điện và giúp lông óng ả.	ALL	ALL	f	{}	Tinh dầu argan, keratin thực vật, nước hoa hồng.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
26	6	6	Dầu Xả Phục Hồi Lông Hư Tổn Mochi Botanical	dau-xa-phuc-hoi-long-mochi-botanical	Dầu xả chuyên sâu dành cho thú cưng da nhạy cảm hoặc lông khô xơ sau khi nhuộm tỉa.	ALL	ADULT	f	{}	Bơ hạt mỡ, dầu dừa ép lạnh, vitamin B5.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
27	5	6	Hạt Mochi Grain-Free Cá Hồi & Khoai Lang Cho Chó	hat-mochi-grain-free-ca-hoi-khoai-lang-cho	Công thức không ngũ cốc, không thịt gà, phù hợp cho chó có cơ địa nhạy cảm hoặc dị ứng đạm gia cầm.	DOG	ADULT	t	{FISH}	Cá hồi Na Uy tươi, khoai lang mật, đậu Hà Lan, dầu hạt lanh, men vi sinh.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
28	5	6	Pate Mochi Thịt Bò Hầm Rau Củ Cho Chó	pate-mochi-thit-bo-ham-rau-cu-cho-cho	Pate tươi chế biến từ thịt bò nạc và cà rốt, bí đỏ, không chất bảo quản nhân tạo.	DOG	ALL	t	{BEEF}	Thịt bò nạc, cà rốt, bí đỏ, dầu ô liu, canxi tự nhiên.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
29	5	6	Xương Gặm Sạch Răng Vị Bạc Hà Mochi	xuong-gam-sach-rang-vi-bac-ha-mochi	Thanh gặm hình sao giúp làm sạch mảng bám, thơm miệng và giảm stress cho chó mọi lứa tuổi.	DOG	ALL	t	{GRAIN}	Tinh bột gạo, bột yến mạch, chiết xuất bạc hà, glycerin thực vật.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
30	5	6	Bánh Thưởng Sấy Lạnh Ức Gà Mochi Cho Chó	banh-thuong-say-lanh-uc-ga-mochi-cho	Ức gà nguyên chất sấy thăng hoa giữ trọn dinh dưỡng, dùng huấn luyện và thưởng cho cún cưng.	DOG	ALL	t	{CHICKEN}	100% ức gà tươi chọn lọc.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
31	5	6	Bánh Thưởng Thịt Cừu Viên Mềm Cho Chó Lớn Tuổi	banh-thuong-thit-cuu-vien-mem-cho-cho-lon-tuoi	Viên thưởng mềm dễ nhai, bổ sung nghệ và chondroitin hỗ trợ khớp cho chó cao tuổi.	DOG	SENIOR	t	{LAMB}	Thịt cừu tươi, khoai tây, tinh bột sắn, bột nghệ, chondroitin.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
32	5	6	Sữa Bột Dinh Dưỡng Mochi Puppy Milk	sua-bot-dinh-duong-mochi-puppy-milk	Sữa thay thế sữa mẹ ít lactose, bổ sung taurine và canxi giúp chó con tăng cân đều.	DOG	PUPPY_KITTEN	t	{DAIRY,SOY}	Bột whey ít lactose, đạm đậu nành tinh chế, dầu thực vật, taurine, DHA.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
33	4	6	Hạt Mochi Grain-Free Thịt Vịt & Cá Tuyết Cho Mèo	hat-mochi-grain-free-thit-vit-ca-tuyet-meo	Công thức không ngũ cốc, ít gây kích ứng tiêu hóa, giàu đạm động vật tự nhiên cho mèo nhạy cảm.	CAT	ADULT	t	{FISH}	Thịt vịt khử nước, cá tuyết, đậu gà, khoai lang, nam việt quất.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
34	4	6	Pate Mochi Cá Hồi Tươi & Bí Đỏ Cho Mèo	pate-mochi-ca-hoi-tuoi-bi-do-meo	Pate nấu chậm từ phi lê cá hồi và bí đỏ giúp đẹp lông và hỗ trợ tiêu hóa.	CAT	ALL	t	{FISH}	Phi lê cá hồi, bí đỏ hấp, nước dùng cá, taurine.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
35	4	6	Súp Thưởng Mochi Ức Gà & Trứng Cút Sấy Nhuyễn	sup-thuong-mochi-uc-ga-trung-cut	Súp thưởng giàu đạm động vật, thích hợp trộn cùng hạt khô để kích thích mèo biếng ăn.	CAT	ALL	t	{CHICKEN,EGG}	Ức gà, lòng đỏ trứng cút, nước hầm gà, prebiotic.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
36	4	6	Gel Dinh Dưỡng Tiêu Búi Lông Mochi Hairball Care	gel-dinh-duong-tieu-bui-long-mochi	Gel mạch nha hỗ trợ bôi trơn đường ruột, đẩy búi lông ra ngoài nhẹ nhàng cho mèo lông dài và mèo lớn tuổi.	CAT	SENIOR	t	{GRAIN}	Chiết xuất mạch nha, dầu hạt lanh, chất xơ táo, vitamin E.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
37	3	6	Bát Ăn Đôi Inox Đế Nhựa Chống Trượt Mochi	bat-an-doi-inox-chong-truot-mochi	Bát ăn và uống nước inox 304 dễ tháo rời vệ sinh, chân đế cao su chống lật đổ.	ALL	ALL	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
38	3	6	Lược Chải Lông Rụng Tự Đẩy Lông Mochi Brush	luoc-chai-long-rung-tu-day-long-mochi	Đầu kim thép bọc hạt nhựa massage êm ái, nút bấm đẩy gọn lớp lông rụng chỉ với một chạm.	ALL	ALL	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
39	3	6	Bóng Cao Su Nhồi Thức Ăn Tương Tác Cho Chó	bong-cao-su-nhoi-thuc-an-cho-cho	Đồ chơi cao su thiên nhiên siêu bền giúp chó giảm buồn chán và rèn luyện trí thông minh.	DOG	ADULT	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
41	3	6	Dây Dắt Yếm Thoáng Khí Phản Quang Cho Chó Mèo	day-dat-yem-thoang-khi-phan-quang-mochi	Thiết kế lưới 3D thoáng khí không siết cổ, có dải phản quang an toàn khi dạo phố buổi tối.	ALL	ALL	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
42	3	6	Đệm Nằm Mùa Hè Vải Lanh Mát Lưng Mochi Cushion	dem-nam-mua-he-vai-lanh-mochi-cushion	Đệm êm ái nâng đỡ cột sống cho thú cưng, vỏ đệm tháo khóa kéo giặt máy tiện lợi.	ALL	SENIOR	f	{}	\N	ACTIVE	\N	2026-12-28 08:32:00.940874+00
43	2	6	Cát Đậu Nành Mochi Tofu Vón Cục Nhanh Hương Trà Xanh	cat-dau-nanh-mochi-tofu-tra-xanh	Cát vệ sinh từ bã đậu nành tự nhiên, ít bụi 99%, khử mùi amoniac hiệu quả và xả bồn cầu được.	CAT	ALL	f	{}	Bã đậu nành thực vật, tinh bột ngô, tinh chất trà xanh khử mùi.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
44	2	6	Dung Dịch Vệ Sinh Tai Chó Mèo Mochi Ear Care	dung-dich-ve-sinh-tai-mochi-ear-care	Làm sạch ráy tai nhẹ nhàng, giảm mùi hôi và ngừa viêm tai do ẩm ướt.	ALL	ALL	f	{}	Chiết xuất cây phỉ, lô hội, axit lactic dịu nhẹ.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
45	2	6	Khăn Ướt Lau Mắt Mũi Khử Mùi Mochi 100 Tờ	khan-uot-lau-mat-mui-mochi-100-to	Khăn ướt không cồn, không hương liệu hóa học, an toàn lau vùng mắt, miệng và bàn chân thú cưng.	ALL	ALL	f	{}	Vải không dệt mềm mịn, nước RO, chiết xuất cúc La Mã.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
46	2	6	Xịt Khử Khuẩn & Khử Mùi Chuồng Trại Mochi Nano	xit-khu-khuan-khu-mui-chuong-trai-mochi	Phân hủy phân tử gây mùi nước tiểu và giữ không gian sống của thú cưng sạch thoáng.	ALL	ALL	f	{}	Enzyme sinh học thực vật, tinh dầu bạc hà, nước tinh khiết.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
47	1	6	Men Vi Sinh Tiêu Hóa Mochi Probiotic Gut Care	men-vi-sinh-tieu-hoa-mochi-probiotic	Bột men vi sinh chứa 5 tỷ lợi khuẩn giúp cân bằng hệ vi sinh đường ruột và giảm mùi phân cho cả chó và mèo.	ALL	ALL	t	{}	Bacillus subtilis, Lactobacillus acidophilus, chất xơ hòa tan inulin.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
48	1	6	Dầu Cá Hồi Na Uy Ép Lạnh Mochi Omega Booster	dau-ca-hoi-na-uy-ep-lanh-mochi-omega	Tinh dầu cá hồi nguyên chất bổ sung EPA & DHA giúp giảm rụng lông và tăng đề kháng da cho chó mèo.	ALL	ALL	t	{FISH}	100% dầu cá hồi Na Uy ép lạnh tinh khiết, vitamin E tự nhiên.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
49	1	6	Viên Nhai Bổ Sung Canxi & Vitamin D3 Mochi Bone	vien-nhai-bo-sung-canxi-vitamin-d3-mochi	Hỗ trợ phát triển hệ xương răng chắc khỏe cho thú cưng đang lớn và thú cưng cao tuổi.	ALL	PUPPY_KITTEN	t	{DAIRY}	Canxi lactat, đạm sữa thủy phân, vitamin D3, phốt pho.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
50	1	6	Bột Thịt Bò Sấy Lạnh Rắc Cơm Mochi Topper	bot-thit-bo-say-lanh-rac-com-mochi	Gia vị rắc hạt 100% thịt bò nguyên chất giúp cải thiện khẩu vị cho chó mèo kén ăn.	ALL	SENIOR	t	{BEEF}	100% thịt thăn bò sấy thăng hoa nghiền mịn.	ACTIVE	\N	2026-12-28 08:32:00.940874+00
\.


--
-- Data for Name: refresh_tokens; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.refresh_tokens (id, user_id, token_hash, expires_at, revoked, created_at) FROM stdin;
1	1	a46f277e5a207df04a9ec7062668a981e4067679e4fab03d46d8b062681904ce	2027-01-04 08:32:08.606181+00	f	2026-12-28 08:32:08.606937+00
\.


--
-- Data for Name: registration_otps; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.registration_otps (id, email, password_hash, full_name, phone, otp_hash, attempt_count, resend_count, expires_at, last_sent_at, consumed_at, created_at) FROM stdin;
\.


--
-- Data for Name: reminders; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.reminders (id, user_id, pet_id, vaccination_id, remind_at, channel, status, sent_at, error_message, created_at) FROM stdin;
\.


--
-- Data for Name: service_price_rules; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.service_price_rules (id, service_id, species, min_weight_kg, max_weight_kg, price, duration_minutes) FROM stdin;
1	1	CAT	4.01	100.00	230000	60
2	1	CAT	0.00	4.00	160000	60
3	1	DOG	15.01	100.00	360000	90
4	1	DOG	5.01	15.00	260000	60
5	1	DOG	0.00	5.00	180000	60
6	2	CAT	4.01	100.00	420000	90
7	2	CAT	0.00	4.00	320000	90
8	2	DOG	15.01	100.00	650000	120
9	2	DOG	5.01	15.00	480000	90
10	2	DOG	0.00	5.00	350000	90
11	3	CAT	4.01	100.00	590000	120
12	3	CAT	0.00	4.00	460000	120
13	3	DOG	15.01	100.00	890000	150
14	3	DOG	5.01	15.00	690000	120
15	3	DOG	0.00	5.00	520000	120
16	4	CAT	4.01	100.00	260000	1440
17	4	CAT	0.00	4.00	190000	1440
18	4	DOG	15.01	100.00	420000	1440
19	4	DOG	5.01	15.00	300000	1440
20	4	DOG	0.00	5.00	220000	1440
\.


--
-- Data for Name: services; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.services (id, name, type, description, is_active, created_at) FROM stdin;
1	Tắm Vệ Sinh Giáng Sinh	SPA	Tắm sữa tắm thảo mộc dịu nhẹ, vệ sinh tai, cắt mài móng, sấy tạo phồng và xịt dưỡng hương quế thông Giáng Sinh tại Mochi Pet.	t	2026-12-28 08:32:01.075205+00
2	Cắt Tỉa Tạo Kiểu Mochi	GROOMING	Tắm sạch, chải gỡ rối và cắt tỉa tạo kiểu theo dáng chuẩn giống (Teddy, Poodle, Pomeranian, mèo lông dài) cùng nơ Giáng Sinh.	t	2026-12-28 08:32:01.075205+00
3	Gói Spa Thư Giãn Toàn Diện	SPA	Combo tắm bùn khoáng, massage thư giãn, ủ dưỡng lông collagen, vệ sinh răng miệng và cắt tỉa gọn gàng toàn thân.	t	2026-12-28 08:32:01.075205+00
4	Khách Sạn Thú Cưng 1 Ngày	HOTEL	Phòng riêng điều hòa ấm áp 24/7, 2 bữa ăn dinh dưỡng theo cân nặng, dắt dạo vui chơi và cập nhật hình ảnh định kỳ.	t	2026-12-28 08:32:01.075205+00
\.


--
-- Data for Name: site_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.site_settings (setting_key, setting_value, updated_at, updated_by) FROM stdin;
ACTIVE_THEME	christmas	2026-12-28 08:32:01.196593+00	\N
\.


--
-- Data for Name: staff_shifts; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.staff_shifts (id, staff_id, day_of_week, start_time, end_time) FROM stdin;
\.


--
-- Data for Name: store_branches; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.store_branches (id, name, is_headquarters, address, phone, latitude, longitude, is_active, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: support_messages; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.support_messages (id, ticket_id, sender_id, sender_role, content, created_at, sender_name) FROM stdin;
\.


--
-- Data for Name: support_tickets; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.support_tickets (id, code, customer_id, subject, status, unread_by_customer, unread_by_admin, last_message_at, created_at, updated_at, customer_name, customer_email) FROM stdin;
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.users (id, email, password_hash, full_name, phone, avatar_url, role, status, created_at, total_spent, membership_tier) FROM stdin;
1	admin@mochipet.com	$2a$12$4XcC/OkfDdlz8m6ZOOfqheoLIWPZsLj4gEuU7LYdSeV6ix2fJqQTS	System Admin	\N	\N	ADMIN	ACTIVE	2026-12-28 08:32:07.215024+00	0	BRONZE
\.


--
-- Data for Name: vouchers; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.vouchers (id, code, name, description, discount_type, discount_value, max_discount_amount, min_order_amount, usage_limit, used_count, starts_at, ends_at, is_active, created_at, updated_at, voucher_scope) FROM stdin;
\.


--
-- Name: addresses_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.addresses_id_seq', 1, false);


--
-- Name: booking_progress_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.booking_progress_id_seq', 1, false);


--
-- Name: bookings_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.bookings_id_seq', 1, false);


--
-- Name: brands_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.brands_id_seq', 6, true);


--
-- Name: cart_items_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.cart_items_id_seq', 1, false);


--
-- Name: carts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.carts_id_seq', 1, false);


--
-- Name: categories_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.categories_id_seq', 6, true);


--
-- Name: inventory_movements_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.inventory_movements_id_seq', 70, true);


--
-- Name: membership_transactions_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.membership_transactions_id_seq', 1, false);


--
-- Name: notifications_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.notifications_id_seq', 1, false);


--
-- Name: order_items_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.order_items_id_seq', 1, false);


--
-- Name: orders_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.orders_id_seq', 1, false);


--
-- Name: outbox_events_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.outbox_events_id_seq', 1, false);


--
-- Name: password_reset_tokens_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.password_reset_tokens_id_seq', 1, false);


--
-- Name: payments_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.payments_id_seq', 1, false);


--
-- Name: pet_vaccinations_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.pet_vaccinations_id_seq', 1, false);


--
-- Name: pets_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.pets_id_seq', 1, false);


--
-- Name: product_images_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.product_images_id_seq', 60, true);


--
-- Name: product_reviews_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.product_reviews_id_seq', 1, false);


--
-- Name: product_variants_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.product_variants_id_seq', 70, true);


--
-- Name: products_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.products_id_seq', 50, true);


--
-- Name: refresh_tokens_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.refresh_tokens_id_seq', 1, true);


--
-- Name: registration_otps_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.registration_otps_id_seq', 1, false);


--
-- Name: reminders_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.reminders_id_seq', 1, false);


--
-- Name: service_price_rules_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.service_price_rules_id_seq', 20, true);


--
-- Name: services_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.services_id_seq', 4, true);


--
-- Name: staff_shifts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.staff_shifts_id_seq', 1, false);


--
-- Name: store_branches_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.store_branches_id_seq', 1, false);


--
-- Name: support_messages_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.support_messages_id_seq', 1, false);


--
-- Name: support_tickets_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.support_tickets_id_seq', 1, false);


--
-- Name: users_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.users_id_seq', 1, true);


--
-- Name: vouchers_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.vouchers_id_seq', 1, false);


--
-- Name: addresses addresses_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.addresses
    ADD CONSTRAINT addresses_pkey PRIMARY KEY (id);


--
-- Name: booking_progress booking_progress_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.booking_progress
    ADD CONSTRAINT booking_progress_pkey PRIMARY KEY (id);


--
-- Name: bookings bookings_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_code_key UNIQUE (code);


--
-- Name: bookings bookings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_pkey PRIMARY KEY (id);


--
-- Name: brands brands_name_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.brands
    ADD CONSTRAINT brands_name_key UNIQUE (name);


--
-- Name: brands brands_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.brands
    ADD CONSTRAINT brands_pkey PRIMARY KEY (id);


--
-- Name: cart_items cart_items_cart_id_variant_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_cart_id_variant_id_key UNIQUE (cart_id, variant_id);


--
-- Name: cart_items cart_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_pkey PRIMARY KEY (id);


--
-- Name: carts carts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_pkey PRIMARY KEY (id);


--
-- Name: carts carts_user_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_key UNIQUE (user_id);


--
-- Name: categories categories_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_pkey PRIMARY KEY (id);


--
-- Name: categories categories_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_slug_key UNIQUE (slug);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: inventory_movements inventory_movements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory_movements
    ADD CONSTRAINT inventory_movements_pkey PRIMARY KEY (id);


--
-- Name: membership_transactions membership_transactions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership_transactions
    ADD CONSTRAINT membership_transactions_pkey PRIMARY KEY (id);


--
-- Name: membership_transactions membership_transactions_source_type_source_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership_transactions
    ADD CONSTRAINT membership_transactions_source_type_source_id_key UNIQUE (source_type, source_id);


--
-- Name: bookings no_overlap_per_groomer; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT no_overlap_per_groomer EXCLUDE USING gist (groomer_id WITH =, tstzrange(start_time, end_time, '[)'::text) WITH &&) WHERE (((status)::text = ANY ((ARRAY['PENDING_DEPOSIT'::character varying, 'CONFIRMED'::character varying, 'CHECKED_IN'::character varying, 'IN_PROGRESS'::character varying])::text[])));


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: order_items order_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_pkey PRIMARY KEY (id);


--
-- Name: orders orders_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_code_key UNIQUE (code);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: outbox_events outbox_events_event_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.outbox_events
    ADD CONSTRAINT outbox_events_event_id_key UNIQUE (event_id);


--
-- Name: outbox_events outbox_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.outbox_events
    ADD CONSTRAINT outbox_events_pkey PRIMARY KEY (id);


--
-- Name: password_reset_tokens password_reset_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_pkey PRIMARY KEY (id);


--
-- Name: password_reset_tokens password_reset_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (id);


--
-- Name: payments payments_txn_ref_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_txn_ref_key UNIQUE (txn_ref);


--
-- Name: pet_vaccinations pet_vaccinations_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pet_vaccinations
    ADD CONSTRAINT pet_vaccinations_pkey PRIMARY KEY (id);


--
-- Name: pets pets_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pets
    ADD CONSTRAINT pets_pkey PRIMARY KEY (id);


--
-- Name: processed_events processed_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.processed_events
    ADD CONSTRAINT processed_events_pkey PRIMARY KEY (event_id, consumer_group);


--
-- Name: product_images product_images_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_images
    ADD CONSTRAINT product_images_pkey PRIMARY KEY (id);


--
-- Name: product_reviews product_reviews_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews
    ADD CONSTRAINT product_reviews_pkey PRIMARY KEY (id);


--
-- Name: product_reviews product_reviews_product_id_customer_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews
    ADD CONSTRAINT product_reviews_product_id_customer_id_key UNIQUE (product_id, customer_id);


--
-- Name: product_variants product_variants_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_pkey PRIMARY KEY (id);


--
-- Name: product_variants product_variants_sku_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_sku_key UNIQUE (sku);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: products products_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_slug_key UNIQUE (slug);


--
-- Name: refresh_tokens refresh_tokens_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);


--
-- Name: refresh_tokens refresh_tokens_token_hash_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: registration_otps registration_otps_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.registration_otps
    ADD CONSTRAINT registration_otps_pkey PRIMARY KEY (id);


--
-- Name: reminders reminders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reminders
    ADD CONSTRAINT reminders_pkey PRIMARY KEY (id);


--
-- Name: service_price_rules service_price_rules_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_price_rules
    ADD CONSTRAINT service_price_rules_pkey PRIMARY KEY (id);


--
-- Name: services services_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.services
    ADD CONSTRAINT services_pkey PRIMARY KEY (id);


--
-- Name: site_settings site_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.site_settings
    ADD CONSTRAINT site_settings_pkey PRIMARY KEY (setting_key);


--
-- Name: staff_shifts staff_shifts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_shifts
    ADD CONSTRAINT staff_shifts_pkey PRIMARY KEY (id);


--
-- Name: staff_shifts staff_shifts_staff_id_day_of_week_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_shifts
    ADD CONSTRAINT staff_shifts_staff_id_day_of_week_key UNIQUE (staff_id, day_of_week);


--
-- Name: store_branches store_branches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.store_branches
    ADD CONSTRAINT store_branches_pkey PRIMARY KEY (id);


--
-- Name: support_messages support_messages_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_messages
    ADD CONSTRAINT support_messages_pkey PRIMARY KEY (id);


--
-- Name: support_tickets support_tickets_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_tickets
    ADD CONSTRAINT support_tickets_code_key UNIQUE (code);


--
-- Name: support_tickets support_tickets_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_tickets
    ADD CONSTRAINT support_tickets_pkey PRIMARY KEY (id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: vouchers vouchers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.vouchers
    ADD CONSTRAINT vouchers_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_addresses_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_addresses_user_id ON public.addresses USING btree (user_id);


--
-- Name: idx_booking_progress_booking_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_booking_progress_booking_created ON public.booking_progress USING btree (booking_id, created_at, id);


--
-- Name: idx_bookings_customer_start; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bookings_customer_start ON public.bookings USING btree (customer_id, start_time DESC);


--
-- Name: idx_bookings_groomer_start; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bookings_groomer_start ON public.bookings USING btree (groomer_id, start_time);


--
-- Name: idx_bookings_status_hold; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_bookings_status_hold ON public.bookings USING btree (status, hold_expires_at);


--
-- Name: idx_inventory_movements_variant_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_inventory_movements_variant_created ON public.inventory_movements USING btree (variant_id, created_at DESC);


--
-- Name: idx_membership_tx_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_membership_tx_user_created ON public.membership_transactions USING btree (user_id, created_at DESC);


--
-- Name: idx_notifications_user_unread_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_user_unread_created ON public.notifications USING btree (user_id, is_read, created_at DESC, id DESC);


--
-- Name: idx_order_items_order_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_order_items_order_id ON public.order_items USING btree (order_id);


--
-- Name: idx_orders_ready_for_shipping; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_ready_for_shipping ON public.orders USING btree (created_at) WHERE ((status)::text = 'READY_FOR_SHIPPING'::text);


--
-- Name: idx_orders_shipper_status_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_shipper_status_created ON public.orders USING btree (shipper_id, status, created_at DESC) WHERE (shipper_id IS NOT NULL);


--
-- Name: idx_orders_status_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_status_created ON public.orders USING btree (status, created_at);


--
-- Name: idx_orders_user_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_user_created ON public.orders USING btree (user_id, created_at DESC);


--
-- Name: idx_outbox_events_unpublished; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_outbox_events_unpublished ON public.outbox_events USING btree (published_at, created_at) WHERE (published_at IS NULL);


--
-- Name: idx_password_reset_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_password_reset_user_id ON public.password_reset_tokens USING btree (user_id);


--
-- Name: idx_payments_booking_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_payments_booking_id ON public.payments USING btree (booking_id);


--
-- Name: idx_payments_order_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_payments_order_id ON public.payments USING btree (order_id);


--
-- Name: idx_payments_paid_status_type; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_payments_paid_status_type ON public.payments USING btree (status, paid_at) WHERE (paid_at IS NOT NULL);


--
-- Name: idx_pet_vaccinations_pet_date; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pet_vaccinations_pet_date ON public.pet_vaccinations USING btree (pet_id, vaccinated_at DESC, id DESC);


--
-- Name: idx_pets_allergen_tags; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pets_allergen_tags ON public.pets USING gin (allergen_tags);


--
-- Name: idx_pets_owner_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_pets_owner_active ON public.pets USING btree (owner_id, created_at DESC) WHERE (deleted_at IS NULL);


--
-- Name: idx_product_images_product_sort; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_images_product_sort ON public.product_images USING btree (product_id, sort_order, id);


--
-- Name: idx_product_reviews_product_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_reviews_product_created ON public.product_reviews USING btree (product_id, created_at DESC, id DESC);


--
-- Name: idx_product_variants_product_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_variants_product_id ON public.product_variants USING btree (product_id);


--
-- Name: idx_products_allergen_tags; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_allergen_tags ON public.products USING gin (allergen_tags);


--
-- Name: idx_products_brand_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_brand_active ON public.products USING btree (brand_id) WHERE (deleted_at IS NULL);


--
-- Name: idx_products_category_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_category_status ON public.products USING btree (category_id, status) WHERE (deleted_at IS NULL);


--
-- Name: idx_products_search_fts; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_products_search_fts ON public.products USING gin (to_tsvector('simple'::regconfig, (((COALESCE(name, ''::character varying))::text || ' '::text) || COALESCE(description, ''::text))));


--
-- Name: idx_refresh_tokens_user_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_refresh_tokens_user_id ON public.refresh_tokens USING btree (user_id);


--
-- Name: idx_registration_otps_email_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_registration_otps_email_created ON public.registration_otps USING btree (lower((email)::text), created_at DESC);


--
-- Name: idx_reminders_pet_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_reminders_pet_id ON public.reminders USING btree (pet_id);


--
-- Name: idx_reminders_status_remind_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_reminders_status_remind_at ON public.reminders USING btree (status, remind_at);


--
-- Name: idx_reminders_vaccination_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_reminders_vaccination_id ON public.reminders USING btree (vaccination_id);


--
-- Name: idx_service_price_rules_service; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_service_price_rules_service ON public.service_price_rules USING btree (service_id);


--
-- Name: idx_staff_shifts_day_staff; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_staff_shifts_day_staff ON public.staff_shifts USING btree (day_of_week, staff_id);


--
-- Name: idx_support_messages_ticket; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_support_messages_ticket ON public.support_messages USING btree (ticket_id, created_at, id);


--
-- Name: idx_support_tickets_admin_queue; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_support_tickets_admin_queue ON public.support_tickets USING btree (unread_by_admin, status, last_message_at DESC);


--
-- Name: idx_support_tickets_customer_last; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_support_tickets_customer_last ON public.support_tickets USING btree (customer_id, last_message_at DESC, id DESC);


--
-- Name: idx_users_customer_phone; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_customer_phone ON public.users USING btree (phone) WHERE (((role)::text = 'CUSTOMER'::text) AND ((status)::text = 'ACTIVE'::text));


--
-- Name: idx_users_role_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_role_status ON public.users USING btree (role, status);


--
-- Name: uq_addresses_default_per_user; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_addresses_default_per_user ON public.addresses USING btree (user_id) WHERE (is_default = true);


--
-- Name: uq_reminders_active_schedule; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_reminders_active_schedule ON public.reminders USING btree (vaccination_id, remind_at, channel) WHERE ((status)::text = ANY ((ARRAY['PENDING'::character varying, 'SENT'::character varying])::text[]));


--
-- Name: uq_store_branches_single_hq; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_store_branches_single_hq ON public.store_branches USING btree (is_headquarters) WHERE (is_headquarters = true);


--
-- Name: uq_users_email_lower; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_users_email_lower ON public.users USING btree (lower((email)::text));


--
-- Name: uq_vouchers_code_upper; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_vouchers_code_upper ON public.vouchers USING btree (upper((code)::text));


--
-- Name: addresses addresses_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.addresses
    ADD CONSTRAINT addresses_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: booking_progress booking_progress_booking_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.booking_progress
    ADD CONSTRAINT booking_progress_booking_id_fkey FOREIGN KEY (booking_id) REFERENCES public.bookings(id) ON DELETE CASCADE;


--
-- Name: booking_progress booking_progress_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.booking_progress
    ADD CONSTRAINT booking_progress_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: bookings bookings_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: bookings bookings_groomer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_groomer_id_fkey FOREIGN KEY (groomer_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: bookings bookings_pet_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_pet_id_fkey FOREIGN KEY (pet_id) REFERENCES public.pets(id) ON DELETE RESTRICT;


--
-- Name: bookings bookings_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.bookings
    ADD CONSTRAINT bookings_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id) ON DELETE RESTRICT;


--
-- Name: cart_items cart_items_cart_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_cart_id_fkey FOREIGN KEY (cart_id) REFERENCES public.carts(id) ON DELETE CASCADE;


--
-- Name: cart_items cart_items_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE CASCADE;


--
-- Name: carts carts_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.carts
    ADD CONSTRAINT carts_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: categories categories_parent_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_parent_id_fkey FOREIGN KEY (parent_id) REFERENCES public.categories(id) ON DELETE RESTRICT;


--
-- Name: payments fk_payments_booking; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES public.bookings(id) ON DELETE RESTRICT;


--
-- Name: inventory_movements inventory_movements_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory_movements
    ADD CONSTRAINT inventory_movements_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: inventory_movements inventory_movements_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.inventory_movements
    ADD CONSTRAINT inventory_movements_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE CASCADE;


--
-- Name: membership_transactions membership_transactions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.membership_transactions
    ADD CONSTRAINT membership_transactions_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: notifications notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: order_items order_items_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- Name: order_items order_items_variant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_variant_id_fkey FOREIGN KEY (variant_id) REFERENCES public.product_variants(id) ON DELETE RESTRICT;


--
-- Name: orders orders_branch_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_branch_id_fkey FOREIGN KEY (branch_id) REFERENCES public.store_branches(id) ON DELETE SET NULL;


--
-- Name: orders orders_created_by_staff_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_created_by_staff_id_fkey FOREIGN KEY (created_by_staff_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: orders orders_shipper_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_shipper_id_fkey FOREIGN KEY (shipper_id) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: orders orders_shipping_voucher_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_shipping_voucher_id_fkey FOREIGN KEY (shipping_voucher_id) REFERENCES public.vouchers(id) ON DELETE SET NULL;


--
-- Name: orders orders_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: orders orders_voucher_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_voucher_id_fkey FOREIGN KEY (voucher_id) REFERENCES public.vouchers(id) ON DELETE SET NULL;


--
-- Name: password_reset_tokens password_reset_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.password_reset_tokens
    ADD CONSTRAINT password_reset_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: payments payments_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE RESTRICT;


--
-- Name: pet_vaccinations pet_vaccinations_pet_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pet_vaccinations
    ADD CONSTRAINT pet_vaccinations_pet_id_fkey FOREIGN KEY (pet_id) REFERENCES public.pets(id) ON DELETE CASCADE;


--
-- Name: pets pets_owner_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.pets
    ADD CONSTRAINT pets_owner_id_fkey FOREIGN KEY (owner_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: product_images product_images_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_images
    ADD CONSTRAINT product_images_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_reviews product_reviews_admin_replied_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews
    ADD CONSTRAINT product_reviews_admin_replied_by_fkey FOREIGN KEY (admin_replied_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: product_reviews product_reviews_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews
    ADD CONSTRAINT product_reviews_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: product_reviews product_reviews_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_reviews
    ADD CONSTRAINT product_reviews_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_variants product_variants_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_variants
    ADD CONSTRAINT product_variants_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: products products_brand_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_brand_id_fkey FOREIGN KEY (brand_id) REFERENCES public.brands(id) ON DELETE SET NULL;


--
-- Name: products products_category_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_category_id_fkey FOREIGN KEY (category_id) REFERENCES public.categories(id) ON DELETE RESTRICT;


--
-- Name: refresh_tokens refresh_tokens_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: reminders reminders_pet_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reminders
    ADD CONSTRAINT reminders_pet_id_fkey FOREIGN KEY (pet_id) REFERENCES public.pets(id) ON DELETE CASCADE;


--
-- Name: reminders reminders_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reminders
    ADD CONSTRAINT reminders_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: reminders reminders_vaccination_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.reminders
    ADD CONSTRAINT reminders_vaccination_id_fkey FOREIGN KEY (vaccination_id) REFERENCES public.pet_vaccinations(id) ON DELETE CASCADE;


--
-- Name: service_price_rules service_price_rules_service_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_price_rules
    ADD CONSTRAINT service_price_rules_service_id_fkey FOREIGN KEY (service_id) REFERENCES public.services(id) ON DELETE CASCADE;


--
-- Name: site_settings site_settings_updated_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.site_settings
    ADD CONSTRAINT site_settings_updated_by_fkey FOREIGN KEY (updated_by) REFERENCES public.users(id) ON DELETE SET NULL;


--
-- Name: staff_shifts staff_shifts_staff_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.staff_shifts
    ADD CONSTRAINT staff_shifts_staff_id_fkey FOREIGN KEY (staff_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: support_messages support_messages_sender_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_messages
    ADD CONSTRAINT support_messages_sender_id_fkey FOREIGN KEY (sender_id) REFERENCES public.users(id) ON DELETE RESTRICT;


--
-- Name: support_messages support_messages_ticket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_messages
    ADD CONSTRAINT support_messages_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES public.support_tickets(id) ON DELETE CASCADE;


--
-- Name: support_tickets support_tickets_customer_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.support_tickets
    ADD CONSTRAINT support_tickets_customer_id_fkey FOREIGN KEY (customer_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict HQal5pX33OjP5xDK4VrMtHhuXB0BONfU7VqSh1oKj7dJl5W3ZsE3aXuyWUIM55u

