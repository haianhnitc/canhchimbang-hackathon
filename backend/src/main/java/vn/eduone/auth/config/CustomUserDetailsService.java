package vn.eduone.auth.config;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.eduone.auth.entity.User;
import vn.eduone.auth.entity.UserType;
import vn.eduone.auth.repository.UserRepository;

import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findAllByUsername(username).stream()
                .sorted(Comparator
                        .comparing((User u) -> u.getUserType() == UserType.ADMIN ? 0 : 1)
                        .thenComparing(User::getId))
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
        return new CustomUserDetails(user);
    }
}
