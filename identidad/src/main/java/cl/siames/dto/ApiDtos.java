package cl.siames.dto;

import cl.siames.model.*;
import jakarta.validation.constraints.*;

public final class ApiDtos {
  private ApiDtos() {}

  public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

  public record RegisterRequest(
      @Email @NotBlank @Size(max = 100) String email,
      @Size(min = 8, max = 10) String password,
      @NotBlank @Size(max = 50) String displayName,
      @Size(max = 100) String surname,
      String run,
      String region,
      String commune,
      @Size(max = 300) String address,
      String birth,
      Role role) {}

  public record UserView(
      Long id,
      String email,
      String displayName,
      String role,
      String surname,
      String run,
      String region,
      String commune,
      String address,
      String birth) {
    public static UserView from(UserAccount u) {
      return new UserView(
          u.getId(),
          u.getEmail(),
          u.getDisplayName(),
          u.getRole().name(),
          u.surname,
          u.run,
          u.region,
          u.commune,
          u.address,
          u.birth);
    }
  }

  public record SessionResponse(String accessToken, UserView user) {}
}
