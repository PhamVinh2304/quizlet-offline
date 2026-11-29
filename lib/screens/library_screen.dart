import 'package:flutter/material.dart';
import '../database/db_helper.dart';
import '../models/study_set.dart';
import '../models/folder.dart';
import '../theme/app_theme.dart';
import 'set_detail_screen.dart';
import 'create_set_screen.dart';
import 'create_folder_screen.dart';

class LibraryScreen extends StatefulWidget {
  const LibraryScreen({super.key});

  @override
  State<LibraryScreen> createState() => _LibraryScreenState();
}

class _LibraryScreenState extends State<LibraryScreen> with SingleTickerProviderStateMixin {
  late TabController _tabController;
  final TextEditingController _searchController = TextEditingController();
  List<StudySet> _sets = [];
  List<Folder> _folders = [];
  bool _isLoading = true;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
    _loadData();
    _searchController.addListener(() {
      _loadData();
    });
  }

  @override
  void dispose() {
    _tabController.dispose();
    _searchController.dispose();
    super.dispose();
  }

  Future<void> _loadData() async {
    final query = _searchController.text.trim();
    final sets = await DBHelper.instance.getAllSets(searchQuery: query.isEmpty ? null : query);
    final folders = await DBHelper.instance.getAllFolders();

    if (mounted) {
      setState(() {
        _sets = sets;
        _folders = query.isEmpty
            ? folders
            : folders.where((f) => f.name.toLowerCase().contains(query.toLowerCase())).toList();
        _isLoading = false;
      });
    }
  }

  void _confirmDeleteSet(StudySet set) {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: AppTheme.cardBg,
        title: const Text('Xóa học phần?'),
        content: Text('Bạn có chắc muốn xóa học phần "${set.title}" không? Thao tác này không thể hoàn tác.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Hủy'),
          ),
          ElevatedButton(
            style: ElevatedButton.styleFrom(backgroundColor: AppTheme.dangerRed),
            onPressed: () async {
              Navigator.pop(ctx);
              await DBHelper.instance.deleteSet(set.id!);
              _loadData();
            },
            child: const Text('Xóa'),
          ),
        ],
      ),
    );
  }

  void _confirmDeleteFolder(Folder folder) {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: AppTheme.cardBg,
        title: const Text('Xóa thư mục?'),
        content: Text('Bạn có chắc muốn xóa thư mục "${folder.name}" không? Các học phần bên trong sẽ không bị xóa mà chỉ được bỏ khỏi thư mục.'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Hủy'),
          ),
          ElevatedButton(
            style: ElevatedButton.styleFrom(backgroundColor: AppTheme.dangerRed),
            onPressed: () async {
              Navigator.pop(ctx);
              await DBHelper.instance.deleteFolder(folder.id!);
              _loadData();
            },
            child: const Text('Xóa'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Thư viện của bạn'),
        bottom: TabBar(
          controller: _tabController,
          indicatorColor: AppTheme.primaryBlue,
          labelColor: AppTheme.primaryBlue,
          unselectedLabelColor: AppTheme.textSecondary,
          tabs: [
            Tab(text: 'Học phần (${_sets.length})'),
            Tab(text: 'Thư mục (${_folders.length})'),
          ],
        ),
      ),
      body: Column(
        children: [
          // Search Bar
          Padding(
            padding: const EdgeInsets.all(16),
            child: TextField(
              controller: _searchController,
              decoration: InputDecoration(
                hintText: 'Tìm kiếm học phần hoặc thư mục...',
                prefixIcon: const Icon(Icons.search, color: AppTheme.textMuted),
                suffixIcon: _searchController.text.isNotEmpty
                    ? IconButton(
                        icon: const Icon(Icons.clear, color: AppTheme.textMuted),
                        onPressed: () => _searchController.clear(),
                      )
                    : null,
                contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
              ),
            ),
          ),
          // Tab views
          Expanded(
            child: _isLoading
                ? const Center(child: CircularProgressIndicator())
                : TabBarView(
                    controller: _tabController,
                    children: [
                      // Sets Tab
                      _sets.isEmpty
                          ? Center(
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  const Icon(Icons.style_outlined, size: 60, color: AppTheme.textMuted),
                                  const SizedBox(height: 12),
                                  const Text('Không tìm thấy học phần nào', style: TextStyle(color: Colors.white, fontSize: 16)),
                                  const SizedBox(height: 12),
                                  ElevatedButton.icon(
                                    onPressed: () {
                                      Navigator.push(
                                        context,
                                        MaterialPageRoute(builder: (_) => const CreateSetScreen()),
                                      ).then((_) => _loadData());
                                    },
                                    icon: const Icon(Icons.add),
                                    label: const Text('Tạo học phần mới'),
                                  ),
                                ],
                              ),
                            )
                          : ListView.builder(
                              padding: const EdgeInsets.symmetric(horizontal: 16),
                              itemCount: _sets.length,
                              itemBuilder: (context, index) {
                                final set = _sets[index];
                                final percentage = (set.progressPercentage * 100).toInt();

                                return Card(
                                  margin: const EdgeInsets.only(bottom: 12),
                                  child: ListTile(
                                    contentPadding: const EdgeInsets.all(16),
                                    title: Text(
                                      set.title,
                                      style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                                    ),
                                    subtitle: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        const SizedBox(height: 4),
                                        Text('${set.totalCards} thuật ngữ • $percentage% đã thuộc', style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13)),
                                        if (set.description.isNotEmpty) ...[
                                          const SizedBox(height: 4),
                                          Text(set.description, style: const TextStyle(color: AppTheme.textMuted, fontSize: 12), maxLines: 1, overflow: TextOverflow.ellipsis),
                                        ],
                                      ],
                                    ),
                                    trailing: PopupMenuButton<String>(
                                      icon: const Icon(Icons.more_vert, color: AppTheme.textSecondary),
                                      color: AppTheme.cardBg,
                                      onSelected: (val) {
                                        if (val == 'delete') {
                                          _confirmDeleteSet(set);
                                        } else if (val == 'study') {
                                          Navigator.push(
                                            context,
                                            MaterialPageRoute(builder: (_) => SetDetailScreen(setId: set.id!)),
                                          ).then((_) => _loadData());
                                        }
                                      },
                                      itemBuilder: (context) => [
                                        const PopupMenuItem(
                                          value: 'study',
                                          child: Row(
                                            children: [
                                              Icon(Icons.play_arrow, color: AppTheme.primaryBlue, size: 20),
                                              SizedBox(width: 8),
                                              Text('Học ngay'),
                                            ],
                                          ),
                                        ),
                                        const PopupMenuItem(
                                          value: 'delete',
                                          child: Row(
                                            children: [
                                              Icon(Icons.delete, color: AppTheme.dangerRed, size: 20),
                                              SizedBox(width: 8),
                                              Text('Xóa học phần'),
                                            ],
                                          ),
                                        ),
                                      ],
                                    ),
                                    onTap: () {
                                      Navigator.push(
                                        context,
                                        MaterialPageRoute(builder: (_) => SetDetailScreen(setId: set.id!)),
                                      ).then((_) => _loadData());
                                    },
                                  ),
                                );
                              },
                            ),

                      // Folders Tab
                      _folders.isEmpty
                          ? Center(
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  const Icon(Icons.folder_open, size: 60, color: AppTheme.textMuted),
                                  const SizedBox(height: 12),
                                  const Text('Chưa có thư mục nào', style: TextStyle(color: Colors.white, fontSize: 16)),
                                  const SizedBox(height: 12),
                                  ElevatedButton.icon(
                                    onPressed: () {
                                      Navigator.push(
                                        context,
                                        MaterialPageRoute(builder: (_) => const CreateFolderScreen()),
                                      ).then((_) => _loadData());
                                    },
                                    icon: const Icon(Icons.add),
                                    label: const Text('Tạo thư mục mới'),
                                  ),
                                ],
                              ),
                            )
                          : ListView.builder(
                              padding: const EdgeInsets.symmetric(horizontal: 16),
                              itemCount: _folders.length,
                              itemBuilder: (context, index) {
                                final folder = _folders[index];
                                return Card(
                                  margin: const EdgeInsets.only(bottom: 12),
                                  child: ListTile(
                                    contentPadding: const EdgeInsets.all(16),
                                    leading: Container(
                                      padding: const EdgeInsets.all(10),
                                      decoration: BoxDecoration(
                                        color: AppTheme.accentCyan.withOpacity(0.15),
                                        borderRadius: BorderRadius.circular(10),
                                      ),
                                      child: const Icon(Icons.folder, color: AppTheme.accentCyan),
                                    ),
                                    title: Text(folder.name, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
                                    subtitle: Text('${folder.setCount} học phần bên trong', style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13)),
                                    trailing: IconButton(
                                      icon: const Icon(Icons.delete_outline, color: AppTheme.textMuted),
                                      onPressed: () => _confirmDeleteFolder(folder),
                                    ),
                                  ),
                                );
                              },
                            ),
                    ],
                  ),
          ),
        ],
      ),
    );
  }
}
