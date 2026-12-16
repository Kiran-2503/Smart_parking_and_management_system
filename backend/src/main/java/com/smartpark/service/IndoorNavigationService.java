package com.smartpark.service;

import com.smartpark.dto.NavigationEdgeDto;
import com.smartpark.dto.NavigationNodeDto;
import com.smartpark.dto.NavigationRouteDto;
import com.smartpark.model.Profile;
import com.smartpark.repository.NavigationRepository;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * Graph-based indoor navigation service using Dijkstra's shortest-path algorithm.
 * Supports multi-floor transitions (elevators, stairs, ramps) and accessibility filtering.
 */
public class IndoorNavigationService {

    private static final Set<String> VALID_NODE_TYPES = Set.of(
            "ENTRANCE", "INTERSECTION", "ELEVATOR", "STAIRS", "RAMP", "SLOT_ANCHOR"
    );

    private final NavigationRepository navRepo;
    private final OwnerStructureService structureService;

    public IndoorNavigationService() {
        this(new NavigationRepository(), new OwnerStructureService());
    }

    public IndoorNavigationService(NavigationRepository navRepo, OwnerStructureService structureService) {
        this.navRepo = navRepo;
        this.structureService = structureService;
    }

    public NavigationRouteDto findRouteToSlot(UUID slotId, boolean accessibleOnly) throws SQLException {
        if (slotId == null) {
            throw new IllegalArgumentException("slotId is required.");
        }
        NavigationRepository.SlotTarget target = navRepo.findSlotTarget(slotId)
                .orElseThrow(() -> new NoSuchElementException("Parking slot not found."));
        if (!"APPROVED".equals(target.approvalStatus)) {
            throw new NoSuchElementException("Facility is not available.");
        }

        List<NavigationNodeDto> nodes = navRepo.listNodesByBuilding(target.buildingId);
        List<NavigationEdgeDto> edges = navRepo.listEdgesByBuilding(target.buildingId);

        if (nodes.isEmpty() || edges.isEmpty()) {
            return NavigationRouteDto.unavailable(slotId,
                    "Indoor navigation is unavailable for this facility (no pathway data configured).");
        }

        Map<UUID, NavigationNodeDto> nodeMap = new HashMap<>();
        List<NavigationNodeDto> entrances = new ArrayList<>();
        NavigationNodeDto destination = null;

        for (NavigationNodeDto n : nodes) {
            nodeMap.put(n.getId(), n);
            if ("ENTRANCE".equals(n.getNodeType())) {
                entrances.add(n);
            }
            if (slotId.equals(n.getSlotId())) {
                destination = n;
            }
        }

        if (entrances.isEmpty() || destination == null) {
            return NavigationRouteDto.unavailable(slotId,
                    "Indoor navigation is unavailable for this slot (missing entrance or slot anchor).");
        }

        // Build adjacency list respecting accessibility constraints
        Map<UUID, List<AdjEdge>> graph = new HashMap<>();
        for (NavigationEdgeDto e : edges) {
            if (accessibleOnly && !e.isAccessible()) continue;
            NavigationNodeDto from = nodeMap.get(e.getFromNodeId());
            NavigationNodeDto to = nodeMap.get(e.getToNodeId());
            if (from == null || to == null) continue;
            if (accessibleOnly && (!isNodeAccessible(from) || !isNodeAccessible(to))) continue;

            double w = e.getWeight().doubleValue();
            graph.computeIfAbsent(from.getId(), k -> new ArrayList<>())
                    .add(new AdjEdge(to.getId(), w, e.getInstruction()));
            if (e.isBidirectional()) {
                graph.computeIfAbsent(to.getId(), k -> new ArrayList<>())
                        .add(new AdjEdge(from.getId(), w, e.getInstruction()));
            }
        }

        // Multi-source Dijkstra from all valid entrances
        Map<UUID, Double> dist = new HashMap<>();
        Map<UUID, UUID> prevNode = new HashMap<>();
        Map<UUID, String> prevInstr = new HashMap<>();
        PriorityQueue<NodeDist> pq = new PriorityQueue<>(Comparator.comparingDouble(nd -> nd.dist));

        for (NavigationNodeDto ent : entrances) {
            if (accessibleOnly && !isNodeAccessible(ent)) continue;
            dist.put(ent.getId(), 0.0);
            pq.add(new NodeDist(ent.getId(), 0.0));
        }

        while (!pq.isEmpty()) {
            NodeDist cur = pq.poll();
            if (cur.dist > dist.getOrDefault(cur.id, Double.MAX_VALUE)) continue;
            if (cur.id.equals(destination.getId())) break;

            for (AdjEdge edge : graph.getOrDefault(cur.id, List.of())) {
                double nd = cur.dist + edge.weight;
                if (nd < dist.getOrDefault(edge.toId, Double.MAX_VALUE)) {
                    dist.put(edge.toId, nd);
                    prevNode.put(edge.toId, cur.id);
                    prevInstr.put(edge.toId, edge.instruction);
                    pq.add(new NodeDist(edge.toId, nd));
                }
            }
        }

        if (!dist.containsKey(destination.getId())) {
            return NavigationRouteDto.unavailable(slotId,
                    accessibleOnly
                            ? "No accessible route found to this slot."
                            : "Destination slot is unreachable from the building entrance.");
        }

        // Reconstruct path
        List<NavigationNodeDto> path = new ArrayList<>();
        List<String> instructions = new ArrayList<>();
        UUID step = destination.getId();
        while (step != null) {
            NavigationNodeDto node = nodeMap.get(step);
            path.add(node);
            String instr = prevInstr.get(step);
            if (instr != null && !instr.isBlank()) {
                instructions.add(instr);
            } else if (prevNode.containsKey(step)) {
                instructions.add("Proceed to " + node.getLabel() + " (Floor " + node.getFloorNumber() + ")");
            }
            step = prevNode.get(step);
        }
        Collections.reverse(path);
        Collections.reverse(instructions);
        if (!path.isEmpty()) {
            instructions.add(0, "Start at " + path.get(0).getLabel() + " (Floor " + path.get(0).getFloorNumber() + ")");
        }

        double totalDist = Math.round(dist.get(destination.getId()) * 100.0) / 100.0;
        return new NavigationRouteDto(
                true, "Route found", slotId, target.floorId, totalDist, path, instructions
        );
    }

    // Owner graph management
    public List<NavigationNodeDto> listNodes(Profile actor, UUID buildingId) throws SQLException {
        structureService.getBuilding(actor, buildingId);
        return navRepo.listNodesByBuilding(buildingId);
    }

    public List<NavigationEdgeDto> listEdges(Profile actor, UUID buildingId) throws SQLException {
        structureService.getBuilding(actor, buildingId);
        return navRepo.listEdgesByBuilding(buildingId);
    }

    public NavigationNodeDto createNode(Profile actor, UUID buildingId, UUID floorId, String nodeType,
                                        String label, BigDecimal posX, BigDecimal posY, BigDecimal posZ,
                                        boolean isAccessible, UUID slotId) throws SQLException {
        structureService.getBuilding(actor, buildingId);
        String normType = nodeType == null ? "" : nodeType.trim().toUpperCase();
        if (!VALID_NODE_TYPES.contains(normType)) {
            throw new IllegalArgumentException("Unsupported nodeType: " + normType);
        }
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Node label is required.");
        }
        return navRepo.createNode(buildingId, floorId, normType, label.trim(),
                posX != null ? posX : BigDecimal.ZERO,
                posY != null ? posY : BigDecimal.ZERO,
                posZ != null ? posZ : BigDecimal.ZERO,
                isAccessible, slotId);
    }

    public NavigationEdgeDto createEdge(Profile actor, UUID buildingId, UUID fromNodeId, UUID toNodeId,
                                        BigDecimal weight, boolean isAccessible,
                                        String instruction, boolean bidirectional) throws SQLException {
        structureService.getBuilding(actor, buildingId);
        if (fromNodeId == null || toNodeId == null || fromNodeId.equals(toNodeId)) {
            throw new IllegalArgumentException("Distinct fromNodeId and toNodeId are required.");
        }
        if (weight == null || weight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Edge weight must be greater than 0.");
        }
        return navRepo.createEdge(buildingId, fromNodeId, toNodeId, weight, isAccessible, instruction, bidirectional);
    }

    public void deleteNode(Profile actor, UUID nodeId) throws SQLException {
        UUID buildingId = navRepo.findNodeBuildingId(nodeId)
                .orElseThrow(() -> new NoSuchElementException("Navigation node not found."));
        structureService.getBuilding(actor, buildingId);
        navRepo.deleteNode(nodeId);
    }

    public void deleteEdge(Profile actor, UUID edgeId) throws SQLException {
        UUID buildingId = navRepo.findEdgeBuildingId(edgeId)
                .orElseThrow(() -> new NoSuchElementException("Navigation edge not found."));
        structureService.getBuilding(actor, buildingId);
        navRepo.deleteEdge(edgeId);
    }

    private static boolean isNodeAccessible(NavigationNodeDto node) {
        return node.isAccessible() && !"STAIRS".equals(node.getNodeType());
    }

    private static final class AdjEdge {
        final UUID toId;
        final double weight;
        final String instruction;

        AdjEdge(UUID toId, double weight, String instruction) {
            this.toId = toId;
            this.weight = weight;
            this.instruction = instruction;
        }
    }

    private static final class NodeDist {
        final UUID id;
        final double dist;

        NodeDist(UUID id, double dist) {
            this.id = id;
            this.dist = dist;
        }
    }
}
