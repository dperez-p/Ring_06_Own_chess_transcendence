/* ************************************************************************** */
/*                                                                            */
/*                                                        :::      ::::::::   */
/*   ConflictException.java                             :+:      :+:    :+:   */
/*                                                    +:+ +:+         +:+     */
/*   By: dperez-p <dperez-p@student.42malaga.com    +#+  +:+       +#+        */
/*                                                +#+#+#+#+#+   +#+           */
/*   Created: 2026/11/17 17:31:09 by dperez-p          #+#    #+#             */
/*   Updated: 2026/11/17 17:31:17 by dperez-p         ###   ########.fr       */
/*                                                                            */
/* ************************************************************************** */

package com.transcendence.chess.common;

// Thrown when the request is valid but clashes with existing data (HTTP 409).
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
