package com.railconnectai.security;

import com.railconnectai.authentication.OAuthAccount;
import com.railconnectai.authentication.OAuthAccountRepository;
import com.railconnectai.users.Role;
import com.railconnectai.users.RoleRepository;
import com.railconnectai.users.User;
import com.railconnectai.users.UserRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Service
public class CustomOidcUserService extends OidcUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OAuthAccountRepository oauthAccountRepository;

    public CustomOidcUserService(UserRepository userRepository,
                                 RoleRepository roleRepository,
                                 OAuthAccountRepository oauthAccountRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.oauthAccountRepository = oauthAccountRepository;
    }

    @Override
    @Transactional
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String email = oidcUser.getEmail();
        String subject = oidcUser.getSubject();
        String fullName = oidcUser.getFullName() != null ? oidcUser.getFullName() : email;

        User user = oauthAccountRepository.findByProviderAndProviderSubjectId("GOOGLE", subject)
                .map(OAuthAccount::getUser)
                .orElseGet(() -> provisionOrLinkUser(subject, email, fullName));

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        Set<GrantedAuthority> authorities = new HashSet<>(oidcUser.getAuthorities());
        user.getRoles().forEach(role -> authorities.add(new SimpleGrantedAuthority(role.getName())));

        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo(), "email");
    }

    private User provisionOrLinkUser(String subject, String email, String fullName) {
        User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Role passengerRole = roleRepository.findByName("ROLE_PASSENGER")
                    .orElseThrow(() -> new IllegalStateException("ROLE_PASSENGER missing"));
            User newUser = new User(fullName, email, null, null, true);
            newUser.setEmailVerified(true);
            newUser.addRole(passengerRole);
            return userRepository.save(newUser);
        });

        oauthAccountRepository.save(new OAuthAccount(user, "GOOGLE", subject, email));
        return user;
    }
}
