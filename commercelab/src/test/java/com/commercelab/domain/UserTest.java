package com.commercelab.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class UserTest {

    private User buyer() {
        return new User("u1", "asha@example.com", Role.INDIVIDUAL_BUYER);
    }

    // ---------- constructor ----------

    // A new user has exactly the first role we gave it.
    @Test
    void newUserHasTheFirstRole() {
        User user = buyer();
        assertEquals(EnumSet.of(Role.INDIVIDUAL_BUYER), user.getRoles());
        assertEquals("u1", user.getId());
        assertEquals("asha@example.com", user.getEmail());
    }

    @Test
    void blankIdIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new User(" ", "asha@example.com", Role.INDIVIDUAL_BUYER));
    }

    @Test
    void emailWithoutAtSignIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new User("u1", "asha.example.com", Role.INDIVIDUAL_BUYER));
    }

    @Test
    void nullEmailIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new User("u1", null, Role.INDIVIDUAL_BUYER));
    }

    // A user must never exist without a role.
    @Test
    void nullFirstRoleIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new User("u1", "asha@example.com", null));
    }

    // ---------- addRole ----------

    @Test
    void addRoleGivesTheUserASecondRole() {
        User user = buyer();
        user.addRole(Role.PARTNER_SELLER);
        assertTrue(user.hasRole(Role.PARTNER_SELLER));
        assertEquals(2, user.getRoles().size());
    }

    // A Set ignores duplicates, so the same role twice is stored once.
    @Test
    void addingTheSameRoleTwiceKeepsOneCopy() {
        User user = buyer();
        user.addRole(Role.INDIVIDUAL_BUYER);
        assertEquals(1, user.getRoles().size());
    }

    @Test
    void addNullRoleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> buyer().addRole(null));
    }

    // ---------- removeRole ----------

    @Test
    void removeRoleTakesTheRoleAway() {
        User user = buyer();
        user.addRole(Role.PARTNER_SELLER);
        user.removeRole(Role.PARTNER_SELLER);
        assertFalse(user.hasRole(Role.PARTNER_SELLER));
        assertTrue(user.hasRole(Role.INDIVIDUAL_BUYER));
    }

    // The last role cannot be removed: a user with no role has no permissions at all.
    @Test
    void removingTheLastRoleIsRejected() {
        User user = buyer();
        assertThrows(IllegalStateException.class, () -> user.removeRole(Role.INDIVIDUAL_BUYER));
        assertTrue(user.hasRole(Role.INDIVIDUAL_BUYER));
    }

    // Removing a role the user does not have changes nothing and does not fail.
    @Test
    void removingARoleTheUserDoesNotHaveDoesNothing() {
        User user = buyer();
        user.removeRole(Role.ADMIN);
        assertEquals(EnumSet.of(Role.INDIVIDUAL_BUYER), user.getRoles());
    }

    @Test
    void removeNullRoleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> buyer().removeRole(null));
    }

    // ---------- hasRole ----------

    @Test
    void hasRoleIsFalseForARoleTheUserLacks() {
        assertFalse(buyer().hasRole(Role.ADMIN));
    }

    @Test
    void hasRoleWithNullIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> buyer().hasRole(null));
    }

    // ---------- getRoles ----------

    // Outside code gets a read-only view, so it cannot sneak ADMIN in.
    @Test
    void returnedRolesCannotBeChangedFromOutside() {
        User user = buyer();
        assertThrows(UnsupportedOperationException.class, () -> user.getRoles().add(Role.ADMIN));
        assertFalse(user.hasRole(Role.ADMIN));
    }

    // ---------- equals / hashCode / toString ----------

    @Test
    void usersWithSameIdAreEqualEvenIfEmailDiffers() {
        User a = new User("u1", "asha@example.com", Role.INDIVIDUAL_BUYER);
        User b = new User("u1", "new@example.com", Role.ADMIN);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void usersWithDifferentIdsAreNotEqual() {
        assertNotEquals(buyer(), new User("u2", "asha@example.com", Role.INDIVIDUAL_BUYER));
    }

    @Test
    void userIsNotEqualToNullOrAnotherType() {
        assertNotEquals(null, buyer());
        assertNotEquals("u1", buyer());
    }

    @Test
    void toStringShowsIdEmailAndRoles() {
        String text = buyer().toString();
        assertTrue(text.contains("u1"));
        assertTrue(text.contains("asha@example.com"));
        assertTrue(text.contains("INDIVIDUAL_BUYER"));
    }
}
