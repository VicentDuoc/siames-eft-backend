package cl.siames.model;

import jakarta.persistence.*;

@Entity
@Table(name = "consulta")
public class Message {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  public String name, email;

  @Column(length = 500)
  public String commentText;
}
