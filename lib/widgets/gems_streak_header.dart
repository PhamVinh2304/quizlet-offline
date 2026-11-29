import 'package:flutter/material.dart';
import '../theme/app_theme.dart';
import '../services/backup_service.dart';

class GemsStreakHeader extends StatelessWidget {
  final int gems;
  final int streak;
  final VoidCallback? onRefresh;

  const GemsStreakHeader({
    super.key,
    required this.gems,
    required this.streak,
    this.onRefresh,
  });

  void _showBackupDialog(BuildContext context) {
    showModalBottomSheet(
      context: context,
      backgroundColor: AppTheme.cardBg,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (ctx) => Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'Sao lưu & Khôi phục',
              style: TextStyle(
                fontSize: 20,
                fontWeight: FontWeight.bold,
                color: Colors.white,
              ),
            ),
            const SizedBox(height: 8),
            const Text(
              'Dữ liệu được lưu trữ hoàn toàn offline trên máy bạn. Bạn có thể xuất file .json để gửi sang máy khác hoặc dự phòng.',
              style: TextStyle(color: AppTheme.textSecondary, fontSize: 14),
            ),
            const SizedBox(height: 20),
            ListTile(
              leading: Container(
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: AppTheme.primaryBlue.withOpacity(0.2),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: const Icon(Icons.upload_file, color: AppTheme.primaryBlue),
              ),
              title: const Text('Xuất sao lưu (Export JSON)'),
              subtitle: const Text('Lưu toàn bộ học phần, thư mục ra file', style: TextStyle(color: AppTheme.textMuted)),
              onTap: () async {
                Navigator.pop(ctx);
                final success = await BackupService.exportData();
                if (context.mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text(success ? 'Đã xuất dữ liệu sao lưu thành công!' : 'Đã hủy hoặc xảy ra lỗi khi xuất file.'),
                      backgroundColor: success ? AppTheme.successGreen : AppTheme.dangerRed,
                    ),
                  );
                }
              },
            ),
            const Divider(color: AppTheme.borderLight),
            ListTile(
              leading: Container(
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: AppTheme.successGreen.withOpacity(0.2),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: const Icon(Icons.download, color: AppTheme.successGreen),
              ),
              title: const Text('Khôi phục dữ liệu (Import JSON)'),
              subtitle: const Text('Nhập file .json từ bộ nhớ máy', style: TextStyle(color: AppTheme.textMuted)),
              onTap: () async {
                Navigator.pop(ctx);
                final success = await BackupService.importData();
                if (context.mounted) {
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text(success ? 'Đã khôi phục dữ liệu thành công!' : 'Khôi phục thất bại hoặc file không hợp lệ.'),
                      backgroundColor: success ? AppTheme.successGreen : AppTheme.dangerRed,
                    ),
                  );
                  if (success && onRefresh != null) {
                    onRefresh!();
                  }
                }
              },
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(
        color: AppTheme.surfaceBg,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppTheme.borderLight),
      ),
      child: Row(
        children: [
          // Gems Pill
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
            decoration: BoxDecoration(
              color: AppTheme.gemGold.withOpacity(0.15),
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: AppTheme.gemGold.withOpacity(0.5)),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.diamond, color: AppTheme.gemGold, size: 20),
                const SizedBox(width: 6),
                Text(
                  '$gems',
                  style: const TextStyle(
                    color: AppTheme.gemGold,
                    fontWeight: FontWeight.bold,
                    fontSize: 15,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 12),
          // Streak Pill
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
            decoration: BoxDecoration(
              color: AppTheme.warningOrange.withOpacity(0.15),
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: AppTheme.warningOrange.withOpacity(0.5)),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.local_fire_department, color: AppTheme.warningOrange, size: 20),
                const SizedBox(width: 6),
                Text(
                  '$streak ngày',
                  style: const TextStyle(
                    color: AppTheme.warningOrange,
                    fontWeight: FontWeight.bold,
                    fontSize: 15,
                  ),
                ),
              ],
            ),
          ),
          const Spacer(),
          // Backup & Restore Action
          IconButton(
            icon: const Icon(Icons.backup_outlined, color: AppTheme.textSecondary),
            tooltip: 'Sao lưu & Khôi phục',
            onPressed: () => _showBackupDialog(context),
          ),
        ],
      ),
    );
  }
}
