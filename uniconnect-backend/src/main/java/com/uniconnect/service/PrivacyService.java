package com.uniconnect.service;

import com.uniconnect.entity.ContextBullet;
import com.uniconnect.entity.Department;
import org.springframework.stereotype.Service;

/**
 * The one place that decides whether a department may be shown a context bullet.
 * Anything that shows context to a department must go through decide(), so the rules cannot drift apart.
 *
 * A bullet is withheld when ANY of these is true:
 *  - the department is not assigned to the case;
 *  - Rule 1: the student hid the bullet. Hidden bullets are never disclosed to anyone;
 *  - Rule 2: the bullet is clinical and the department is not clinical;
 *  - Rule 3: the bullet is scoped to a different department.
 * The order below only decides which reason is reported. Each condition blocks on its own.
 */
@Service
public class PrivacyService {

    public enum Reason { DEPARTMENT_NOT_ASSIGNED, HIDDEN, CLINICAL_PROTECTED, OTHER_DEPARTMENT }

    /** reason is null when the bullet is visible. */
    public record Decision(boolean visible, Reason reason) {
        static Decision show() {
            return new Decision(true, null);
        }

        static Decision withhold(Reason reason) {
            return new Decision(false, reason);
        }
    }

    public Decision decide(ContextBullet bullet, Department target, boolean targetIsAssignedToCase) {
        if (!targetIsAssignedToCase) {
            return Decision.withhold(Reason.DEPARTMENT_NOT_ASSIGNED);
        }
        if (bullet.isHidden()) {
            return Decision.withhold(Reason.HIDDEN);
        }
        if (bullet.isClinical() && !target.isClinical()) {
            return Decision.withhold(Reason.CLINICAL_PROTECTED);
        }
        if (bullet.getDepartment() != null && !bullet.getDepartment().getId().equals(target.getId())) {
            return Decision.withhold(Reason.OTHER_DEPARTMENT);
        }
        return Decision.show();
    }
}
