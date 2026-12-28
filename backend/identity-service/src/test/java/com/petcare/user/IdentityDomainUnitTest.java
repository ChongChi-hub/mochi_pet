package com.petcare.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.petcare.common.domain.MembershipTier;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.domain.User;
import org.junit.jupiter.api.Test;

class IdentityDomainUnitTest {

    @Test
    void userImplementsJwtSubjectAndMembershipTierProgressesMonotonically() {
        User user = new User();
        user.setEmail("member@mochipet.local");
        user.setFullName("Khách Thân Thiết");
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        user.setTotalSpent(5_500_000L);
        user.setMembershipTier(MembershipTier.fromSpend(user.getTotalSpent()));

        assertThat(user.getEmail()).isEqualTo("member@mochipet.local");
        assertThat(user.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(user.getMembershipTier()).isEqualTo(MembershipTier.GOLD);
        assertThat(MembershipTier.maxTier(MembershipTier.GOLD, MembershipTier.SILVER)).isEqualTo(MembershipTier.GOLD);
    }
}
