package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.feature.account.model.*;
import cz.artcollectionmanager.feature.account.repository.OrganizationMemberRepository;
import cz.artcollectionmanager.feature.account.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;

    public OrganizationMember createWithAdmin(String name, OrganizationType type, User admin) {
        Organization organization = Organization.builder()
                .name(name)
                .type(type)
                .build();
        organizationRepository.save(organization);

        OrganizationMember member = OrganizationMember.builder()
                .id(new OrganizationMemberId(admin.getId(), organization.getId()))
                .user(admin)
                .organization(organization)
                .role(Role.ADMIN)
                .build();
        return memberRepository.save(member);
    }

    public Optional<OrganizationMember> findMemberByUserId(UUID userId) {
        return memberRepository.findByUserId(userId);
    }
}
