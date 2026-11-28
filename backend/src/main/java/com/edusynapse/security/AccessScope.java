package com.edusynapse.security;

import com.edusynapse.entity.Role;
import com.edusynapse.entity.User;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.UserRepository;
import com.edusynapse.util.CurrentUser;
import org.springframework.stereotype.Component;

/**
 * Data-visibility rule: ADMIN sees every branch; BRANCH_MANAGER and FACULTY see only their own branch.
 * A non-admin with no branch assigned sees nothing.
 */
@Component
public class AccessScope {
    private static final Long NOTHING = -1L;
    private final UserRepository users;

    public AccessScope(UserRepository users) { this.users = users; }

    /** null = unrestricted (admin); otherwise the only branch id this user may see. */
    public Long branchId() {
        User u = users.findByEmailIgnoreCase(CurrentUser.email()).orElse(null);
        if (u == null) return NOTHING;
        if (u.getRole() == Role.ADMIN) return null;
        return u.getBranch() == null ? NOTHING : u.getBranch().getId();
    }

    /** Hides records of other branches by reporting them as not found. */
    public void requireVisible(Long branchId) {
        Long scope = branchId();
        if (scope != null && !scope.equals(branchId)) throw new ResourceNotFoundException("Record not found");
    }
}
