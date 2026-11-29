import 'package:flutter/material.dart';
import '../models/flashcard.dart';
import '../theme/app_theme.dart';
import '../services/tts_service.dart';

class CustomCardTile extends StatelessWidget {
  final Flashcard card;
  final ValueChanged<bool> onToggleStar;

  const CustomCardTile({
    super.key,
    required this.card,
    required this.onToggleStar,
  });

  Color _getStatusColor(String status) {
    switch (status) {
      case 'mastered':
        return AppTheme.successGreen;
      case 'learning':
        return AppTheme.warningOrange;
      default:
        return AppTheme.textMuted;
    }
  }

  String _getStatusText(String status) {
    switch (status) {
      case 'mastered':
        return 'Đã thành thạo';
      case 'learning':
        return 'Đang học';
      default:
        return 'Chưa học';
    }
  }

  @override
  Widget build(BuildContext context) {
    final statusColor = _getStatusColor(card.status);

    return Container(
      margin: const EdgeInsets.only(bottom: 10),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: AppTheme.cardBg,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: card.isStarred ? AppTheme.gemGold.withOpacity(0.5) : AppTheme.borderLight,
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      card.term,
                      style: const TextStyle(
                        fontSize: 16,
                        fontWeight: FontWeight.bold,
                        color: Colors.white,
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      card.definition,
                      style: const TextStyle(
                        fontSize: 14,
                        color: AppTheme.textSecondary,
                        height: 1.3,
                      ),
                    ),
                  ],
                ),
              ),
              Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  IconButton(
                    icon: const Icon(Icons.volume_up, size: 20, color: AppTheme.textSecondary),
                    onPressed: () {
                      TTSService.instance.speak(card.term);
                    },
                  ),
                  IconButton(
                    icon: Icon(
                      card.isStarred ? Icons.star : Icons.star_border,
                      size: 22,
                      color: card.isStarred ? AppTheme.gemGold : AppTheme.textMuted,
                    ),
                    onPressed: () => onToggleStar(!card.isStarred),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: 6),
          Row(
            children: [
              Container(
                width: 8,
                height: 8,
                decoration: BoxDecoration(
                  color: statusColor,
                  shape: BoxShape.circle,
                ),
              ),
              const SizedBox(width: 6),
              Text(
                _getStatusText(card.status),
                style: TextStyle(
                  color: statusColor,
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                ),
              ),
              if (card.reviewCount > 0) ...[
                const SizedBox(width: 10),
                Text(
                  '• Ôn ${card.reviewCount} lần',
                  style: const TextStyle(
                    color: AppTheme.textMuted,
                    fontSize: 11,
                  ),
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}
