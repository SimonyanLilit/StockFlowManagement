package com.stockflow.service.port;

import com.stockflow.domain.enums.PasswordCodePurpose;
import com.stockflow.entity.User;

/** Sends password verification codes through an external delivery channel. */
public interface PasswordCodeSender {

  /** Delivers a password verification code to the supplied user. */
  void sendPasswordCode(User user, PasswordCodePurpose purpose, String code, long validMinutes);
}
