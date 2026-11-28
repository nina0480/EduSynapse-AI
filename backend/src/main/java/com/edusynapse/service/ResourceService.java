package com.edusynapse.service;

import com.edusynapse.dto.ResourceDto;
import com.edusynapse.entity.Branch;
import com.edusynapse.entity.Resource;
import com.edusynapse.entity.ResourceType;
import com.edusynapse.exception.BadRequestException;
import com.edusynapse.exception.ConflictException;
import com.edusynapse.exception.ForbiddenException;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.ResourceRepository;
import com.edusynapse.security.AccessScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ResourceService {
    private final ResourceRepository repo;
    private final BranchRepository branches;
    private final ActivityService activity;
    private final AccessScope access;

    public ResourceService(ResourceRepository repo, BranchRepository branches, ActivityService activity, AccessScope access) {
        this.repo = repo; this.branches = branches; this.activity = activity; this.access = access;
    }

    @Transactional(readOnly = true)
    public List<ResourceDto.Response> list(String q, Long branchId, ResourceType type) {
        Long scope = access.branchId();
        if (scope != null) branchId = scope;
        return repo.search(q == null ? "" : q.trim(), branchId, type).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ResourceDto.Response get(Long id) { return toResponse(find(id)); }

    public ResourceDto.Response create(ResourceDto.Request r) {
        Resource x = new Resource();
        apply(x, r, null);
        x = repo.save(x);
        activity.log("RESOURCE_CREATED", "Added " + x.getName() + " (" + x.getQuantity() + ") to " + x.getBranch().getName(), x.getBranch());
        return toResponse(x);
    }

    public ResourceDto.Response update(Long id, ResourceDto.Request r) {
        Resource x = find(id);
        apply(x, r, id);
        x = repo.save(x);
        activity.log("RESOURCE_UPDATED", "Updated " + x.getName() + " at " + x.getBranch().getName(), x.getBranch());
        return toResponse(x);
    }

    public void delete(Long id) {
        Resource x = find(id);
        repo.delete(x);
        activity.log("RESOURCE_DELETED", "Removed " + x.getName() + " from " + x.getBranch().getName(), x.getBranch());
    }

    private Resource find(Long id) {
        Resource x = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Resource " + id + " not found"));
        access.requireVisible(x.getBranch().getId());
        return x;
    }

    private void apply(Resource x, ResourceDto.Request r, Long selfId) {
        Branch b = branches.findById(r.branchId()).orElseThrow(() -> new BadRequestException("Selected branch does not exist"));
        Long scope = access.branchId();
        if (scope != null && !scope.equals(b.getId())) throw new ForbiddenException("You can only manage resources of your own branch");
        if (r.availableQuantity() > r.quantity()) throw new BadRequestException("Available quantity cannot exceed total quantity");
        String name = r.name().trim();
        boolean dup = selfId == null ? repo.existsByBranchIdAndResourceTypeAndNameIgnoreCase(b.getId(), r.resourceType(), name)
                : repo.existsByBranchIdAndResourceTypeAndNameIgnoreCaseAndIdNot(b.getId(), r.resourceType(), name, selfId);
        if (dup) throw new ConflictException("This branch already has a resource with the same type and name");
        x.setBranch(b); x.setResourceType(r.resourceType()); x.setName(name); x.setQuantity(r.quantity());
        x.setAvailableQuantity(r.availableQuantity()); x.setStatus(r.status());
    }

    private ResourceDto.Response toResponse(Resource x) {
        double util = x.getQuantity() == 0 ? 0 : Math.round((x.getQuantity() - x.getAvailableQuantity()) * 1000.0 / x.getQuantity()) / 10.0;
        return new ResourceDto.Response(x.getId(), x.getBranch().getId(), x.getBranch().getName(), x.getResourceType(), x.getName(),
                x.getQuantity(), x.getAvailableQuantity(), util, x.getStatus());
    }
}
