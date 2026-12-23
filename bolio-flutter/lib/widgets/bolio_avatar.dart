import 'package:flutter/material.dart';
import '../models/chat_models.dart';

class BolioAvatar extends StatelessWidget {
  final BolioContact contact;
  final double radius;

  const BolioAvatar({
    super.key,
    required this.contact,
    this.radius = 24,
  });

  @override
  Widget build(BuildContext context) {
    return Stack(
      children: [
        CircleAvatar(
          radius: radius,
          backgroundColor: contact.color,
          child: Text(
            contact.initials,
            style: TextStyle(
              color: Colors.white,
              fontWeight: FontWeight.w700,
              fontSize: radius * 0.56,
            ),
          ),
        ),
        if (contact.isOnline)
          Positioned(
            right: 0,
            bottom: 0,
            child: Container(
              width: radius * 0.54,
              height: radius * 0.54,
              decoration: BoxDecoration(
                color: const Color(0xFF22C55E),
                shape: BoxShape.circle,
                border: Border.all(
                  color: Theme.of(context).scaffoldBackgroundColor,
                  width: 2,
                ),
              ),
            ),
          ),
      ],
    );
  }
}
