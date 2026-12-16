-- ============================================================================
-- SmartPark - Indoor Navigation Graph Migration
-- Migration: 009_indoor_navigation.sql
-- ============================================================================

CREATE TABLE public.navigation_nodes (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id    UUID NOT NULL REFERENCES public.parking_buildings(id) ON DELETE CASCADE,
    floor_id       UUID NOT NULL REFERENCES public.parking_floors(id) ON DELETE CASCADE,
    node_type      TEXT NOT NULL CHECK (
                       node_type IN ('ENTRANCE', 'INTERSECTION', 'ELEVATOR', 'STAIRS', 'RAMP', 'SLOT_ANCHOR')
                   ),
    label          TEXT NOT NULL CHECK (char_length(trim(label)) >= 1),
    pos_x          NUMERIC(10, 3) NOT NULL DEFAULT 0,
    pos_y          NUMERIC(10, 3) NOT NULL DEFAULT 0,
    pos_z          NUMERIC(10, 3) NOT NULL DEFAULT 0,
    is_accessible  BOOLEAN NOT NULL DEFAULT true,
    slot_id        UUID REFERENCES public.parking_slots(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_nav_nodes_building_id ON public.navigation_nodes(building_id);
CREATE INDEX idx_nav_nodes_floor_id ON public.navigation_nodes(floor_id);
CREATE INDEX idx_nav_nodes_slot_id ON public.navigation_nodes(slot_id) WHERE slot_id IS NOT NULL;

CREATE TRIGGER trg_navigation_nodes_updated_at
    BEFORE UPDATE ON public.navigation_nodes
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

CREATE TABLE public.navigation_edges (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id    UUID NOT NULL REFERENCES public.parking_buildings(id) ON DELETE CASCADE,
    from_node_id   UUID NOT NULL REFERENCES public.navigation_nodes(id) ON DELETE CASCADE,
    to_node_id     UUID NOT NULL REFERENCES public.navigation_nodes(id) ON DELETE CASCADE,
    weight         NUMERIC(10, 3) NOT NULL CHECK (weight > 0),
    is_accessible  BOOLEAN NOT NULL DEFAULT true,
    instruction    TEXT,
    bidirectional  BOOLEAN NOT NULL DEFAULT true,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_nav_edge_distinct_nodes CHECK (from_node_id <> to_node_id)
);

CREATE INDEX idx_nav_edges_building_id ON public.navigation_edges(building_id);
CREATE INDEX idx_nav_edges_from_node ON public.navigation_edges(from_node_id);
CREATE INDEX idx_nav_edges_to_node ON public.navigation_edges(to_node_id);

ALTER TABLE public.navigation_nodes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.navigation_edges ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Public views navigation nodes of approved facilities; owners manage own"
    ON public.navigation_nodes FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_nodes.building_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins manage navigation nodes"
    ON public.navigation_nodes FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_nodes.building_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_nodes.building_id
              AND pf.owner_id = auth.uid()
        )
    );

CREATE POLICY "Public views navigation edges of approved facilities; owners manage own"
    ON public.navigation_edges FOR SELECT
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_edges.building_id
              AND (pf.approval_status = 'APPROVED' OR pf.owner_id = auth.uid())
        )
    );

CREATE POLICY "Owners and admins manage navigation edges"
    ON public.navigation_edges FOR ALL
    USING (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_edges.building_id
              AND pf.owner_id = auth.uid()
        )
    )
    WITH CHECK (
        public.is_admin()
        OR EXISTS (
            SELECT 1 FROM public.parking_buildings pb
            JOIN public.parking_facilities pf ON pf.id = pb.facility_id
            WHERE pb.id = navigation_edges.building_id
              AND pf.owner_id = auth.uid()
        )
    );

GRANT SELECT ON public.navigation_nodes, public.navigation_edges TO anon, authenticated;
GRANT INSERT, UPDATE, DELETE ON public.navigation_nodes, public.navigation_edges TO authenticated;
