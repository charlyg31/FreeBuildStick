package fr.freebuild.debugstick.protection;

/**
 * Réponse d'une protection, de la plus forte à la plus faible.
 * FLAG_UNSET refuse aussi, mais n'empêche pas un claim situé dans la même région d'autoriser.
 */
public enum Verdict { DENIED, FLAG_OFF, ALLOWED, FLAG_UNSET, OUTSIDE }
